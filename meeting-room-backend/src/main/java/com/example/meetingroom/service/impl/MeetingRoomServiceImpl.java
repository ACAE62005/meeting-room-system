package com.example.meetingroom.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.meetingroom.dto.RoomRecommendationDTO;
import com.example.meetingroom.dto.RoomSearchDTO;
import com.example.meetingroom.entity.Equipment;
import com.example.meetingroom.entity.MeetingRoom;
import com.example.meetingroom.entity.TimeSlot;
import com.example.meetingroom.mapper.EquipmentMapper;
import com.example.meetingroom.mapper.MeetingRoomMapper;
import com.example.meetingroom.mapper.TimeSlotMapper;
import com.example.meetingroom.service.MeetingRoomService;
import com.example.meetingroom.util.EquipmentNameUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MeetingRoomServiceImpl implements MeetingRoomService {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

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
    public List<RoomRecommendationDTO> recommendRooms(RoomSearchDTO query) {
        RoomSearchDTO safeQuery = query == null ? new RoomSearchDTO() : query;
        LambdaQueryWrapper<MeetingRoom> roomWrapper = new LambdaQueryWrapper<>();
        roomWrapper.eq(MeetingRoom::getStatus, "AVAILABLE")
                .ge(safeQuery.getCapacity() != null, MeetingRoom::getCapacity, safeQuery.getCapacity())
                .orderByAsc(MeetingRoom::getCapacity);
        List<MeetingRoom> candidates = meetingRoomMapper.selectList(roomWrapper).stream()
                .filter(room -> matchesKeyword(room, safeQuery.getKeyword()))
                .toList();
        if (candidates.isEmpty()) {
            return List.of();
        }

        Map<Long, List<String>> roomEquipmentMap = buildRoomEquipmentMap(candidates);
        Map<Long, List<TimeSlot>> roomFreeSlotMap = buildRoomFreeSlotMap(candidates);
        List<String> requiredEquipment = normalizeEquipmentList(safeQuery.getRequiredEquipment());
        Set<String> requiredEquipmentSet = normalizeEquipmentSet(requiredEquipment);

        return candidates.stream()
                .map(room -> buildRecommendation(
                        room,
                        safeQuery,
                        requiredEquipment,
                        requiredEquipmentSet,
                        roomEquipmentMap.getOrDefault(room.getId(), List.of()),
                        roomFreeSlotMap.getOrDefault(room.getId(), List.of())))
                .sorted(Comparator.comparingInt(RoomRecommendationDTO::getTotalScore)
                        .reversed()
                        .thenComparing(RoomRecommendationDTO::getRecommendedStartTime,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                .limit(3)
                .toList();
    }

    private RoomRecommendationDTO buildRecommendation(MeetingRoom room,
                                                      RoomSearchDTO query,
                                                      List<String> requiredEquipment,
                                                      Set<String> requiredEquipmentSet,
                                                      List<String> roomEquipment,
                                                      List<TimeSlot> freeSlots) {
        Set<String> normalizedRoomEquipment = normalizeEquipmentSet(roomEquipment);
        int capacityScore = calculateCapacityScore(query.getCapacity(), room.getCapacity());
        int timeScore = calculateTimeScore(query.getStartTime(), query.getEndTime(), freeSlots);
        int equipmentScore = calculateEquipmentScore(requiredEquipmentSet, normalizedRoomEquipment);
        TimeSlot bestSlot = findBestSlot(query.getStartTime(), query.getEndTime(), freeSlots);
        List<String> matchedEquipment = requiredEquipment.stream()
                .filter(item -> normalizedRoomEquipment.contains(EquipmentNameUtils.toCanonicalKey(item)))
                .toList();

        RoomRecommendationDTO recommendation = new RoomRecommendationDTO();
        recommendation.setRoomId(room.getId());
        recommendation.setRoomName(room.getName());
        recommendation.setCapacity(room.getCapacity());
        recommendation.setLocation(room.getLocation());
        recommendation.setStatus(room.getStatus());
        recommendation.setCapacityScore(capacityScore);
        recommendation.setTimeScore(timeScore);
        recommendation.setEquipmentScore(equipmentScore);
        recommendation.setTotalScore(capacityScore + timeScore + equipmentScore);
        recommendation.setAvailableSlotCount(freeSlots.size());
        recommendation.setMatchedEquipmentCount(matchedEquipment.size());
        recommendation.setRequiredEquipmentCount(requiredEquipment.size());
        recommendation.setMatchedEquipment(matchedEquipment);
        recommendation.setRoomEquipment(roomEquipment);

        if (bestSlot != null) {
            recommendation.setRecommendedTimeSlotId(bestSlot.getId());
            recommendation.setRecommendedStartTime(bestSlot.getStartTime());
            recommendation.setRecommendedEndTime(bestSlot.getEndTime());
        }

        recommendation.setRecommendationReason(buildRecommendationReason(
                room,
                query,
                requiredEquipment,
                matchedEquipment,
                bestSlot));
        return recommendation;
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
        if (freeSlots.isEmpty()) {
            return 0;
        }
        if (requestStart == null || requestEnd == null) {
            return 40;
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

    private Map<Long, List<String>> buildRoomEquipmentMap(List<MeetingRoom> rooms) {
        List<Long> roomIds = rooms.stream().map(MeetingRoom::getId).toList();
        LambdaQueryWrapper<Equipment> equipmentWrapper = new LambdaQueryWrapper<>();
        equipmentWrapper.in(Equipment::getRoomId, roomIds);
        List<Equipment> equipmentList = equipmentMapper.selectList(equipmentWrapper);

        Map<Long, List<String>> result = new HashMap<>();
        for (Equipment equipment : equipmentList) {
            if (equipment.getEquipmentName() == null) {
                continue;
            }
            result.computeIfAbsent(equipment.getRoomId(), key -> new ArrayList<>())
                    .add(EquipmentNameUtils.toDisplayName(equipment.getEquipmentName()));
        }
        result.replaceAll((key, value) -> value.stream().distinct().sorted().toList());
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

    private List<String> normalizeEquipmentList(List<String> equipmentList) {
        if (equipmentList == null || equipmentList.isEmpty()) {
            return List.of();
        }
        return equipmentList.stream()
                .filter(item -> item != null && !item.isBlank())
                .map(EquipmentNameUtils::toDisplayName)
                .distinct()
                .toList();
    }

    private Set<String> normalizeEquipmentSet(List<String> equipmentList) {
        if (equipmentList == null || equipmentList.isEmpty()) {
            return Set.of();
        }
        return equipmentList.stream()
                .filter(item -> item != null && !item.isBlank())
                .map(EquipmentNameUtils::toCanonicalKey)
                .collect(Collectors.toSet());
    }

    private boolean matchesKeyword(MeetingRoom room, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return true;
        }
        String normalizedKeyword = keyword.trim().toLowerCase();
        return (room.getName() != null && room.getName().toLowerCase().contains(normalizedKeyword))
                || (room.getLocation() != null && room.getLocation().toLowerCase().contains(normalizedKeyword));
    }

    private TimeSlot findBestSlot(LocalDateTime requestStart, LocalDateTime requestEnd, List<TimeSlot> freeSlots) {
        if (freeSlots == null || freeSlots.isEmpty()) {
            return null;
        }
        if (requestStart == null || requestEnd == null) {
            return freeSlots.stream()
                    .min(Comparator.comparing(TimeSlot::getStartTime, Comparator.nullsLast(Comparator.naturalOrder())))
                    .orElse(null);
        }
        return freeSlots.stream()
                .min(Comparator.comparingLong(slot -> calculateSlotGapMinutes(requestStart, requestEnd, slot)))
                .orElse(null);
    }

    private String buildRecommendationReason(MeetingRoom room,
                                             RoomSearchDTO query,
                                             List<String> requiredEquipment,
                                             List<String> matchedEquipment,
                                             TimeSlot bestSlot) {
        List<String> reasons = new ArrayList<>();

        if (query.getCapacity() != null && room.getCapacity() != null) {
            int diff = room.getCapacity() - query.getCapacity();
            if (diff == 0) {
                reasons.add("会议室容量与参会人数完全匹配");
            } else if (diff > 0 && diff <= 5) {
                reasons.add("会议室容量充足且利用率较高");
            } else if (diff > 5) {
                reasons.add("会议室容量满足需求，适合中大型会议");
            }
        }

        if (!requiredEquipment.isEmpty()) {
            reasons.add("设备匹配 " + matchedEquipment.size() + "/" + requiredEquipment.size() + " 项");
        }

        if (bestSlot != null && bestSlot.getStartTime() != null && bestSlot.getEndTime() != null) {
            String prefix = query.getStartTime() != null && query.getEndTime() != null ? "推荐时段接近目标时间" : "当前最近可预约时段";
            reasons.add(prefix + "：" + TIME_FORMATTER.format(bestSlot.getStartTime()) + " - " + TIME_FORMATTER.format(bestSlot.getEndTime()));
        } else {
            reasons.add("当前暂无可直接预约时段");
        }

        return String.join("；", reasons);
    }
}
