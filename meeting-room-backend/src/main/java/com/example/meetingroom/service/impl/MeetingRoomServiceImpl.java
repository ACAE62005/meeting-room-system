package com.example.meetingroom.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.meetingroom.dto.RoomSearchDTO;
import com.example.meetingroom.entity.Equipment;
import com.example.meetingroom.entity.MeetingRoom;
import com.example.meetingroom.entity.TimeSlot;
import com.example.meetingroom.mapper.EquipmentMapper;
import com.example.meetingroom.mapper.MeetingRoomMapper;
import com.example.meetingroom.mapper.TimeSlotMapper;
import com.example.meetingroom.service.MeetingRoomService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MeetingRoomServiceImpl implements MeetingRoomService {

    private final MeetingRoomMapper meetingRoomMapper;
    private final EquipmentMapper equipmentMapper;
    private final TimeSlotMapper timeSlotMapper;

    @Override
    public MeetingRoom getRoomDetail(Long roomId) {
        return meetingRoomMapper.selectById(roomId);
    }

    @Override
    public List<MeetingRoom> listAvailableRooms(Integer requiredCapacity) {
        LambdaQueryWrapper<MeetingRoom> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MeetingRoom::getStatus, "AVAILABLE")
                .ge(requiredCapacity != null, MeetingRoom::getCapacity, requiredCapacity)
                .orderByAsc(MeetingRoom::getCapacity);
        return meetingRoomMapper.selectList(wrapper);
    }

    @Override
    public List<MeetingRoom> recommendRooms(RoomSearchDTO query) {
        if (query == null) {
            query = new RoomSearchDTO();
        }

        LambdaQueryWrapper<MeetingRoom> roomWrapper = new LambdaQueryWrapper<>();
        roomWrapper.eq(MeetingRoom::getStatus, "AVAILABLE");
        List<MeetingRoom> candidates = meetingRoomMapper.selectList(roomWrapper);
        if (candidates.isEmpty()) {
            return List.of();
        }

        Map<Long, Set<String>> roomEquipmentMap = buildRoomEquipmentMap(candidates);
        Map<Long, List<TimeSlot>> roomFreeSlotMap = buildRoomFreeSlotMap(candidates);
        Set<String> requiredEquipment = normalizeRequiredEquipment(query.getRequiredEquipment());

        RoomSearchDTO finalQuery = query;

        return candidates.stream()
                .sorted(Comparator.comparingInt((MeetingRoom room) -> calculateTotalScore(
                                room,
                                finalQuery,
                                requiredEquipment,
                                roomEquipmentMap.getOrDefault(room.getId(), Set.of()),
                                roomFreeSlotMap.getOrDefault(room.getId(), List.of())))
                        .reversed())
                .limit(3)
                .toList();
    }

    private int calculateTotalScore(MeetingRoom room,
                                    RoomSearchDTO query,
                                    Set<String> requiredEquipment,
                                    Set<String> roomEquipment,
                                    List<TimeSlot> freeSlots) {
        int capacityScore = calculateCapacityScore(query.getCapacity(), room.getCapacity());
        int timeScore = calculateTimeScore(query.getStartTime(), query.getEndTime(), freeSlots);
        int equipmentScore = calculateEquipmentScore(requiredEquipment, roomEquipment);
        return capacityScore + timeScore + equipmentScore;
    }

    private int calculateCapacityScore(Integer requiredCapacity, Integer roomCapacity) {
        if (requiredCapacity == null || requiredCapacity <= 0 || roomCapacity == null) {
            return 0;
        }
        int diff = roomCapacity - requiredCapacity;
        if (diff >= 0) {
            return Math.max(0, 40 - diff * 2);
        }
        return Math.max(0, 40 + diff * 4);
    }

    private int calculateTimeScore(LocalDateTime requestStart, LocalDateTime requestEnd, List<TimeSlot> freeSlots) {
        if (requestStart == null || requestEnd == null || freeSlots.isEmpty()) {
            return 0;
        }

        long minGapMinutes = freeSlots.stream()
                .mapToLong(slot -> calculateSlotGapMinutes(requestStart, requestEnd, slot))
                .min()
                .orElse(Long.MAX_VALUE);

        if (minGapMinutes == Long.MAX_VALUE) {
            return 0;
        }

        return Math.max(0, 40 - (int) (minGapMinutes / 15));
    }

    private long calculateSlotGapMinutes(LocalDateTime requestStart, LocalDateTime requestEnd, TimeSlot slot) {
        LocalDateTime slotStart = slot.getStartTime();
        LocalDateTime slotEnd = slot.getEndTime();
        if (slotStart == null || slotEnd == null) {
            return Long.MAX_VALUE;
        }
        if (!slotEnd.isBefore(requestStart) && !slotStart.isAfter(requestEnd)) {
            return 0;
        }
        if (slotEnd.isBefore(requestStart)) {
            return Duration.between(slotEnd, requestStart).toMinutes();
        }
        return Duration.between(requestEnd, slotStart).toMinutes();
    }

    private int calculateEquipmentScore(Set<String> requiredEquipment, Set<String> roomEquipment) {
        if (requiredEquipment.isEmpty()) {
            return 0;
        }
        long matchedCount = requiredEquipment.stream().filter(roomEquipment::contains).count();
        return (int) Math.round((matchedCount * 20.0) / requiredEquipment.size());
    }

    private Map<Long, Set<String>> buildRoomEquipmentMap(List<MeetingRoom> rooms) {
        List<Long> roomIds = rooms.stream().map(MeetingRoom::getId).toList();
        LambdaQueryWrapper<Equipment> equipmentWrapper = new LambdaQueryWrapper<>();
        equipmentWrapper.in(Equipment::getRoomId, roomIds);
        List<Equipment> equipmentList = equipmentMapper.selectList(equipmentWrapper);

        Map<Long, Set<String>> result = new HashMap<>();
        for (Equipment equipment : equipmentList) {
            if (equipment.getEquipmentName() == null) {
                continue;
            }
            result.computeIfAbsent(equipment.getRoomId(), key -> new HashSet<>())
                    .add(equipment.getEquipmentName().trim().toLowerCase());
        }
        return result;
    }

    private Map<Long, List<TimeSlot>> buildRoomFreeSlotMap(List<MeetingRoom> rooms) {
        List<Long> roomIds = rooms.stream().map(MeetingRoom::getId).toList();
        LambdaQueryWrapper<TimeSlot> timeSlotWrapper = new LambdaQueryWrapper<>();
        timeSlotWrapper.in(TimeSlot::getRoomId, roomIds)
                .eq(TimeSlot::getStatus, "FREE");
        List<TimeSlot> slots = timeSlotMapper.selectList(timeSlotWrapper);
        return slots.stream().collect(Collectors.groupingBy(TimeSlot::getRoomId));
    }

    private Set<String> normalizeRequiredEquipment(List<String> requiredEquipment) {
        if (requiredEquipment == null || requiredEquipment.isEmpty()) {
            return Set.of();
        }
        return requiredEquipment.stream()
                .filter(item -> item != null && !item.isBlank())
                .map(item -> item.trim().toLowerCase())
                .collect(Collectors.toSet());
    }
}
