package com.example.meetingroom.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.meetingroom.entity.Reservation;
import com.example.meetingroom.entity.TimeSlot;
import com.example.meetingroom.mapper.ReservationMapper;
import com.example.meetingroom.mapper.TimeSlotMapper;
import com.example.meetingroom.util.BookingWindowUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TimeSlotRollingService {

    private static final LocalTime BUSINESS_START_TIME = LocalTime.of(8, 0);
    private static final LocalTime BUSINESS_END_TIME = LocalTime.of(18, 0);

    private final TimeSlotMapper timeSlotMapper;
    private final ReservationMapper reservationMapper;

    @Transactional(rollbackFor = Exception.class)
    public void ensureUpcomingSlots(Long roomId) {
        ensureUpcomingSlots(List.of(roomId));
    }

    @Transactional(rollbackFor = Exception.class)
    public void ensureUpcomingSlots(List<Long> roomIds) {
        List<Long> distinctRoomIds = roomIds == null ? List.of() : roomIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (distinctRoomIds.isEmpty()) {
            return;
        }

        LocalDate today = LocalDate.now();
        LocalDate latestDate = BookingWindowUtils.latestBookableDate();
        LocalDateTime windowStart = LocalDateTime.of(today, LocalTime.MIN);
        LocalDateTime windowEnd = LocalDateTime.of(latestDate.plusDays(1), LocalTime.MIN);

        LambdaQueryWrapper<TimeSlot> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(TimeSlot::getRoomId, distinctRoomIds)
                .ge(TimeSlot::getStartTime, windowStart)
                .lt(TimeSlot::getStartTime, windowEnd)
                .orderByAsc(TimeSlot::getRoomId)
                .orderByAsc(TimeSlot::getStartTime);
        List<TimeSlot> existingSlots = timeSlotMapper.selectList(wrapper);

        Map<Long, TimeSlot> existingSlotById = existingSlots.stream()
                .collect(Collectors.toMap(TimeSlot::getId, Function.identity()));
        Map<SlotKey, TimeSlot> standardSlotMap = existingSlots.stream()
                .filter(this::isStandardHalfHourSlot)
                .collect(Collectors.toMap(
                        slot -> new SlotKey(slot.getRoomId(), slot.getStartTime(), slot.getEndTime()),
                        Function.identity(),
                        (left, right) -> left));

        LambdaQueryWrapper<Reservation> reservationWrapper = new LambdaQueryWrapper<>();
        reservationWrapper.in(Reservation::getRoomId, distinctRoomIds);
        List<Reservation> reservations = reservationMapper.selectList(reservationWrapper);

        List<ReservationWindow> reservationWindows = reservations.stream()
                .map(reservation -> toReservationWindow(reservation, existingSlotById.get(reservation.getTimeSlotId())))
                .filter(Objects::nonNull)
                .filter(window -> !window.endTime().isBefore(windowStart) && window.startTime().isBefore(windowEnd))
                .toList();

        for (Long roomId : distinctRoomIds) {
            for (LocalDate date = today; !date.isAfter(latestDate); date = date.plusDays(1)) {
                for (LocalTime cursor = BUSINESS_START_TIME;
                     cursor.isBefore(BUSINESS_END_TIME);
                     cursor = cursor.plusMinutes(BookingWindowUtils.SLOT_MINUTES)) {
                    LocalDateTime startTime = LocalDateTime.of(date, cursor);
                    LocalDateTime endTime = startTime.plusMinutes(BookingWindowUtils.SLOT_MINUTES);
                    if (endTime.toLocalTime().isAfter(BUSINESS_END_TIME)) {
                        break;
                    }

                    SlotKey slotKey = new SlotKey(roomId, startTime, endTime);
                    if (standardSlotMap.containsKey(slotKey)) {
                        continue;
                    }

                    TimeSlot slot = new TimeSlot();
                    slot.setRoomId(roomId);
                    slot.setStartTime(startTime);
                    slot.setEndTime(endTime);
                    slot.setStatus("FREE");
                    timeSlotMapper.insert(slot);
                    standardSlotMap.put(slotKey, slot);
                }
            }
        }

        for (ReservationWindow reservationWindow : reservationWindows) {
            SlotKey startKey = new SlotKey(
                    reservationWindow.roomId(),
                    reservationWindow.startTime(),
                    reservationWindow.startTime().plusMinutes(BookingWindowUtils.SLOT_MINUTES));
            TimeSlot startSlot = standardSlotMap.get(startKey);
            if (startSlot == null) {
                continue;
            }

            Reservation reservation = reservationWindow.reservation();
            int normalizedDuration = normalizeDurationMinutes(reservationWindow.durationMinutes());
            if (!startSlot.getId().equals(reservation.getTimeSlotId())
                    || !Integer.valueOf(normalizedDuration).equals(reservation.getDurationMinutes())) {
                reservation.setTimeSlotId(startSlot.getId());
                reservation.setDurationMinutes(normalizedDuration);
                reservationMapper.updateById(reservation);
            }
        }

        for (TimeSlot slot : existingSlots) {
            if (isStandardHalfHourSlot(slot)) {
                if (!"FREE".equals(slot.getStatus())) {
                    slot.setStatus("FREE");
                    timeSlotMapper.updateById(slot);
                }
                continue;
            }
            timeSlotMapper.deleteById(slot.getId());
        }

        Set<SlotKey> occupiedSlotKeys = new HashSet<>();
        for (ReservationWindow reservationWindow : reservationWindows) {
            if ("CANCELLED".equalsIgnoreCase(reservationWindow.reservation().getStatus())) {
                continue;
            }

            LocalDateTime cursor = reservationWindow.startTime();
            for (int i = 0; i < reservationWindow.durationMinutes(); i += BookingWindowUtils.SLOT_MINUTES) {
                LocalDateTime endTime = cursor.plusMinutes(BookingWindowUtils.SLOT_MINUTES);
                occupiedSlotKeys.add(new SlotKey(reservationWindow.roomId(), cursor, endTime));
                cursor = endTime;
            }
        }

        for (Map.Entry<SlotKey, TimeSlot> entry : standardSlotMap.entrySet()) {
            TimeSlot slot = entry.getValue();
            String expectedStatus = occupiedSlotKeys.contains(entry.getKey()) ? "BOOKED" : "FREE";
            if (!expectedStatus.equals(slot.getStatus())) {
                slot.setStatus(expectedStatus);
                timeSlotMapper.updateById(slot);
            }
        }
    }

    private ReservationWindow toReservationWindow(Reservation reservation, TimeSlot anchorSlot) {
        if (reservation == null || anchorSlot == null || anchorSlot.getStartTime() == null) {
            return null;
        }

        int durationMinutes = reservation.getDurationMinutes() == null
                ? (int) Duration.between(anchorSlot.getStartTime(), anchorSlot.getEndTime()).toMinutes()
                : reservation.getDurationMinutes();
        durationMinutes = normalizeDurationMinutes(durationMinutes);
        LocalDateTime startTime = anchorSlot.getStartTime();
        LocalDateTime endTime = startTime.plusMinutes(durationMinutes);
        return new ReservationWindow(reservation, reservation.getRoomId(), startTime, endTime, durationMinutes);
    }

    private int normalizeDurationMinutes(int durationMinutes) {
        if (durationMinutes <= 0) {
            return BookingWindowUtils.SLOT_MINUTES;
        }
        if (durationMinutes % BookingWindowUtils.SLOT_MINUTES != 0) {
            return ((durationMinutes + BookingWindowUtils.SLOT_MINUTES - 1) / BookingWindowUtils.SLOT_MINUTES)
                    * BookingWindowUtils.SLOT_MINUTES;
        }
        return durationMinutes;
    }

    private boolean isStandardHalfHourSlot(TimeSlot slot) {
        if (slot.getRoomId() == null || slot.getStartTime() == null || slot.getEndTime() == null) {
            return false;
        }
        long durationMinutes = Duration.between(slot.getStartTime(), slot.getEndTime()).toMinutes();
        return durationMinutes == BookingWindowUtils.SLOT_MINUTES
                && slot.getStartTime().getMinute() % BookingWindowUtils.SLOT_MINUTES == 0
                && slot.getEndTime().getMinute() % BookingWindowUtils.SLOT_MINUTES == 0;
    }

    private record SlotKey(Long roomId, LocalDateTime startTime, LocalDateTime endTime) {
    }

    private record ReservationWindow(Reservation reservation,
                                     Long roomId,
                                     LocalDateTime startTime,
                                     LocalDateTime endTime,
                                     int durationMinutes) {
    }
}
