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
import com.example.meetingroom.service.TimeSlotRollingService;
import com.example.meetingroom.util.BookingWindowUtils;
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
    private static final int FULL_MATCH_BONUS = 10;

    private final MeetingRoomMapper meetingRoomMapper;
    private final EquipmentMapper equipmentMapper;
    private final TimeSlotMapper timeSlotMapper;
    private final TimeSlotRollingService timeSlotRollingService;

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
        BookingWindowUtils.validateAvailabilityRange(safeQuery.getStartTime(), safeQuery.getEndTime());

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

        timeSlotRollingService.ensureUpcomingSlots(candidates.stream().map(MeetingRoom::getId).toList());
        Map<Long, List<String>> roomEquipmentMap = buildRoomEquipmentMap(candidates);
        Map<Long, List<TimeSlot>> roomFreeSlotMap = buildRoomFreeSlotMap(candidates, safeQuery.getStartTime(), safeQuery.getEndTime());
        candidates = candidates.stream()
                .filter(room -> !roomFreeSlotMap.getOrDefault(room.getId(), List.of()).isEmpty())
                .toList();
        if (candidates.isEmpty()) {
            return List.of();
        }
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
                .sorted(Comparator.comparing(RoomRecommendationDTO::getFullConditionMatched)
                        .reversed()
                        .thenComparing(Comparator.comparingInt(RoomRecommendationDTO::getTotalScore)
                        .reversed()
                        .thenComparing(RoomRecommendationDTO::getRecommendedStartTime,
                                Comparator.nullsLast(Comparator.naturalOrder()))))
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
        int requestedDurationMinutes = getRequestedDurationMinutes(query);
        int capacityScore = calculateCapacityScore(query.getCapacity(), room.getCapacity());
        int timeScore = calculateTimeScore(query.getStartTime(), query.getEndTime(), freeSlots, requestedDurationMinutes);
        int equipmentScore = calculateEquipmentScore(requiredEquipmentSet, normalizedRoomEquipment);
        TimeSlot bestSlot = findBestSlot(query.getStartTime(), query.getEndTime(), freeSlots, requestedDurationMinutes);
        List<String> matchedEquipment = requiredEquipment.stream()
                .filter(item -> normalizedRoomEquipment.contains(EquipmentNameUtils.toCanonicalKey(item)))
                .toList();
        boolean fullConditionMatched = isCapacityMatched(query.getCapacity(), room.getCapacity())
                && bestSlot != null
                && isEquipmentMatched(requiredEquipmentSet, matchedEquipment);
        int bonusScore = fullConditionMatched ? FULL_MATCH_BONUS : 0;
        int totalScore = capacityScore + timeScore + equipmentScore + bonusScore;

        RoomRecommendationDTO recommendation = new RoomRecommendationDTO();
        recommendation.setRoomId(room.getId());
        recommendation.setRoomName(room.getName());
        recommendation.setCapacity(room.getCapacity());
        recommendation.setLocation(room.getLocation());
        recommendation.setStatus(room.getStatus());
        recommendation.setCapacityScore(capacityScore);
        recommendation.setTimeScore(timeScore);
        recommendation.setEquipmentScore(equipmentScore);
        recommendation.setBonusScore(bonusScore);
        recommendation.setTotalScore(totalScore);
        recommendation.setAvailableSlotCount(freeSlots.size());
        recommendation.setMatchedEquipmentCount(matchedEquipment.size());
        recommendation.setRequiredEquipmentCount(requiredEquipment.size());
        recommendation.setFullConditionMatched(fullConditionMatched);
        recommendation.setMatchedEquipment(matchedEquipment);
        recommendation.setRoomEquipment(roomEquipment);

        if (bestSlot != null) {
            recommendation.setRecommendedTimeSlotId(bestSlot.getId());
            recommendation.setRecommendedStartTime(bestSlot.getStartTime());
            recommendation.setRecommendedEndTime(bestSlot.getStartTime().plusMinutes(requestedDurationMinutes));
        }

        recommendation.setRecommendationReason(buildRecommendationReason(
                room,
                query,
                requiredEquipment,
                matchedEquipment,
                bestSlot,
                requestedDurationMinutes,
                fullConditionMatched));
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

    private int calculateTimeScore(LocalDateTime requestStart,
                                   LocalDateTime requestEnd,
                                   List<TimeSlot> freeSlots,
                                   int requestedDurationMinutes) {
        if (freeSlots.isEmpty()) {
            return 0;
        }
        TimeSlot bestSlot = findBestSlot(requestStart, requestEnd, freeSlots, requestedDurationMinutes);
        if (bestSlot == null) {
            return 0;
        }
        if (requestStart == null || requestEnd == null) {
            return 40;
        }

        long minGapMinutes = calculateSlotGapMinutes(
                requestStart,
                requestEnd,
                bestSlot.getStartTime(),
                bestSlot.getStartTime().plusMinutes(requestedDurationMinutes));

        if (minGapMinutes == Long.MAX_VALUE) {
            return 0;
        }

        return Math.max(0, 40 - (int) (minGapMinutes / 15));
    }

    private long calculateSlotGapMinutes(LocalDateTime requestStart,
                                         LocalDateTime requestEnd,
                                         TimeSlot slot) {
        return calculateSlotGapMinutes(requestStart, requestEnd, slot.getStartTime(), slot.getEndTime());
    }

    private long calculateSlotGapMinutes(LocalDateTime requestStart,
                                         LocalDateTime requestEnd,
                                         LocalDateTime slotStart,
                                         LocalDateTime slotEnd) {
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

    private boolean isCapacityMatched(Integer requiredCapacity, Integer roomCapacity) {
        return requiredCapacity == null || requiredCapacity <= 0 || (roomCapacity != null && roomCapacity >= requiredCapacity);
    }

    private boolean isEquipmentMatched(Set<String> requiredEquipment, List<String> matchedEquipment) {
        return requiredEquipment.isEmpty() || matchedEquipment.size() >= requiredEquipment.size();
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

    private Map<Long, List<TimeSlot>> buildRoomFreeSlotMap(List<MeetingRoom> rooms,
                                                           LocalDateTime requestedStartTime,
                                                           LocalDateTime requestedEndTime) {
        List<Long> roomIds = rooms.stream().map(MeetingRoom::getId).toList();
        LocalDateTime normalizedStartTime = BookingWindowUtils.normalizeQueryStart(requestedStartTime);
        LocalDateTime normalizedEndTime = BookingWindowUtils.normalizeQueryEnd(requestedEndTime);
        LambdaQueryWrapper<TimeSlot> timeSlotWrapper = new LambdaQueryWrapper<>();
        timeSlotWrapper.in(TimeSlot::getRoomId, roomIds)
                .eq(TimeSlot::getStatus, "FREE")
                .ge(TimeSlot::getStartTime, normalizedStartTime)
                .le(TimeSlot::getEndTime, normalizedEndTime);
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

    private TimeSlot findBestSlot(LocalDateTime requestStart,
                                  LocalDateTime requestEnd,
                                  List<TimeSlot> freeSlots,
                                  int requestedDurationMinutes) {
        if (freeSlots == null || freeSlots.isEmpty()) {
            return null;
        }
        List<TimeSlot> candidateStartSlots = findReservableStartSlots(freeSlots, requestedDurationMinutes);
        if (candidateStartSlots.isEmpty()) {
            return null;
        }
        if (requestStart == null || requestEnd == null) {
            return candidateStartSlots.stream()
                    .min(Comparator.comparing(TimeSlot::getStartTime, Comparator.nullsLast(Comparator.naturalOrder())))
                    .orElse(null);
        }
        return candidateStartSlots.stream()
                .min(Comparator.comparingLong(slot -> calculateSlotGapMinutes(
                        requestStart,
                        requestEnd,
                        slot.getStartTime(),
                        slot.getStartTime().plusMinutes(requestedDurationMinutes))))
                .orElse(null);
    }

    private String buildRecommendationReason(MeetingRoom room,
                                             RoomSearchDTO query,
                                             List<String> requiredEquipment,
                                             List<String> matchedEquipment,
                                             TimeSlot bestSlot,
                                             int requestedDurationMinutes,
                                             boolean fullConditionMatched) {
        List<String> reasons = new ArrayList<>();

        if (fullConditionMatched) {
            reasons.add("已满足容量、时间、设备等全部筛选条件，优先推荐");
        }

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

        if (bestSlot != null && bestSlot.getStartTime() != null) {
            String prefix = query.getStartTime() != null && query.getEndTime() != null ? "推荐时段接近目标时间" : "当前最近可预约时段";
            LocalDateTime bestEndTime = bestSlot.getStartTime().plusMinutes(requestedDurationMinutes);
            reasons.add(prefix + "：" + TIME_FORMATTER.format(bestSlot.getStartTime()) + " - " + TIME_FORMATTER.format(bestEndTime));
        } else {
            reasons.add("当前暂无可直接预约时段");
        }

        return String.join("；", reasons);
    }

    private int getRequestedDurationMinutes(RoomSearchDTO query) {
        if (query == null || query.getStartTime() == null || query.getEndTime() == null) {
            return BookingWindowUtils.SLOT_MINUTES;
        }
        long durationMinutes = Duration.between(query.getStartTime(), query.getEndTime()).toMinutes();
        if (durationMinutes <= 0) {
            return BookingWindowUtils.SLOT_MINUTES;
        }
        long normalizedMinutes = ((durationMinutes + BookingWindowUtils.SLOT_MINUTES - 1) / BookingWindowUtils.SLOT_MINUTES)
                * BookingWindowUtils.SLOT_MINUTES;
        return (int) normalizedMinutes;
    }

    private List<TimeSlot> findReservableStartSlots(List<TimeSlot> freeSlots, int requestedDurationMinutes) {
        if (freeSlots == null || freeSlots.isEmpty()) {
            return List.of();
        }

        Map<LocalDateTime, TimeSlot> slotMap = freeSlots.stream()
                .filter(slot -> slot.getStartTime() != null && slot.getEndTime() != null)
                .collect(Collectors.toMap(TimeSlot::getStartTime, slot -> slot, (left, right) -> left));

        int requiredSlotCount = Math.max(1, requestedDurationMinutes / BookingWindowUtils.SLOT_MINUTES);
        return freeSlots.stream()
                .filter(slot -> hasContinuousSlots(slotMap, slot.getStartTime(), requiredSlotCount))
                .sorted(Comparator.comparing(TimeSlot::getStartTime))
                .toList();
    }

    private boolean hasContinuousSlots(Map<LocalDateTime, TimeSlot> slotMap,
                                       LocalDateTime startTime,
                                       int requiredSlotCount) {
        LocalDateTime cursor = startTime;
        for (int i = 0; i < requiredSlotCount; i++) {
            TimeSlot slot = slotMap.get(cursor);
            if (slot == null || slot.getEndTime() == null) {
                return false;
            }
            if (!slot.getEndTime().equals(cursor.plusMinutes(BookingWindowUtils.SLOT_MINUTES))) {
                return false;
            }
            cursor = slot.getEndTime();
        }
        return true;
    }
}
