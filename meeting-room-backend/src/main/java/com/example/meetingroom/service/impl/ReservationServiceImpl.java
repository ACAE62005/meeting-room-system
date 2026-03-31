package com.example.meetingroom.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.meetingroom.common.AuthException;
import com.example.meetingroom.dto.ReservationCreateDTO;
import com.example.meetingroom.dto.ReservationViewDTO;
import com.example.meetingroom.entity.MeetingRoom;
import com.example.meetingroom.entity.Reservation;
import com.example.meetingroom.entity.TimeSlot;
import com.example.meetingroom.mapper.MeetingRoomMapper;
import com.example.meetingroom.mapper.ReservationMapper;
import com.example.meetingroom.mapper.TimeSlotMapper;
import com.example.meetingroom.service.ReservationService;
import com.example.meetingroom.service.TimeSlotRollingService;
import com.example.meetingroom.util.BookingWindowUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReservationServiceImpl implements ReservationService {

    private final ReservationMapper reservationMapper;
    private final TimeSlotMapper timeSlotMapper;
    private final MeetingRoomMapper meetingRoomMapper;
    private final TimeSlotRollingService timeSlotRollingService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean createReservation(Long currentUserId, ReservationCreateDTO command) {
        if (currentUserId == null || currentUserId <= 0) {
            return false;
        }
        int durationMinutes = BookingWindowUtils.normalizeDurationMinutes(command.getDurationMinutes());
        timeSlotRollingService.ensureUpcomingSlots(command.getRoomId());

        TimeSlot timeSlot = timeSlotMapper.selectById(command.getTimeSlotId());
        if (timeSlot == null) {
            return false;
        }
        BookingWindowUtils.validateReservableSlot(timeSlot.getStartTime());
        if (!timeSlot.getRoomId().equals(command.getRoomId()) || !"FREE".equals(timeSlot.getStatus())) {
            return false;
        }

        List<TimeSlot> reservationSlots = findReservableSlots(command.getRoomId(), timeSlot.getStartTime(), durationMinutes);
        if (reservationSlots.isEmpty()) {
            return false;
        }

        Reservation reservation = new Reservation();
        reservation.setUserId(currentUserId);
        reservation.setRoomId(command.getRoomId());
        reservation.setTimeSlotId(command.getTimeSlotId());
        reservation.setDurationMinutes(durationMinutes);
        reservation.setCreateTime(LocalDateTime.now());
        reservation.setStatus(command.getStatus() == null || command.getStatus().isBlank() ? "CONFIRMED" : command.getStatus());

        int inserted = reservationMapper.insert(reservation);
        if (inserted <= 0) {
            return false;
        }

        for (TimeSlot reservationSlot : reservationSlots) {
            reservationSlot.setStatus("BOOKED");
            if (timeSlotMapper.updateById(reservationSlot) <= 0) {
                return false;
            }
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean cancelReservation(Long reservationId, Long currentUserId, String currentUserRole) {
        Reservation reservation = reservationMapper.selectById(reservationId);
        if (reservation == null) {
            return false;
        }
        if ("CANCELLED".equals(reservation.getStatus())) {
            return true;
        }
        boolean isAdmin = "ADMIN".equalsIgnoreCase(currentUserRole);
        if (!isAdmin && (currentUserId == null || !currentUserId.equals(reservation.getUserId()))) {
            throw new AuthException(403, "只能取消自己的预约");
        }

        TimeSlot anchorSlot = timeSlotMapper.selectById(reservation.getTimeSlotId());
        LocalDateTime reservationEndTime = resolveReservationEndTime(reservation, anchorSlot);
        if (reservationEndTime != null && !reservationEndTime.isAfter(LocalDateTime.now())) {
            throw new AuthException(400, "已结束的预约不能取消");
        }

        reservation.setStatus("CANCELLED");
        int updated = reservationMapper.updateById(reservation);
        if (updated <= 0) {
            return false;
        }

        List<TimeSlot> reservationSlots = findReservationSlots(reservation);
        for (TimeSlot timeSlot : reservationSlots) {
            if ("FREE".equals(timeSlot.getStatus())) {
                continue;
            }
            timeSlot.setStatus("FREE");
            if (timeSlotMapper.updateById(timeSlot) <= 0) {
                return false;
            }
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteReservationRecord(Long reservationId, Long currentUserId, String currentUserRole) {
        Reservation reservation = reservationMapper.selectById(reservationId);
        if (reservation == null) {
            return false;
        }

        boolean isAdmin = "ADMIN".equalsIgnoreCase(currentUserRole);
        if (!isAdmin && (currentUserId == null || !currentUserId.equals(reservation.getUserId()))) {
            throw new AuthException(403, "只能删除自己的预约记录");
        }

        if (!"CANCELLED".equals(reservation.getStatus())) {
            throw new AuthException(400, "请先取消预约后再删除记录");
        }

        return reservationMapper.deleteById(reservationId) > 0;
    }

    @Override
    public List<ReservationViewDTO> listCurrentUserReservations(Long currentUserId) {
        if (currentUserId == null || currentUserId <= 0) {
            return List.of();
        }

        List<Reservation> reservations = reservationMapper.findByUserId(currentUserId);
        if (reservations == null || reservations.isEmpty()) {
            return List.of();
        }

        List<Long> roomIds = reservations.stream().map(Reservation::getRoomId).distinct().toList();
        List<Long> slotIds = reservations.stream().map(Reservation::getTimeSlotId).distinct().toList();

        Map<Long, MeetingRoom> roomMap = meetingRoomMapper.selectBatchIds(roomIds).stream()
                .collect(Collectors.toMap(MeetingRoom::getId, Function.identity()));
        Map<Long, TimeSlot> slotMap = timeSlotMapper.selectBatchIds(slotIds).stream()
                .collect(Collectors.toMap(TimeSlot::getId, Function.identity()));

        return reservations.stream().map(reservation -> {
            MeetingRoom room = roomMap.get(reservation.getRoomId());
            TimeSlot slot = slotMap.get(reservation.getTimeSlotId());
            int durationMinutes = resolveDurationMinutes(reservation, slot);
            LocalDateTime endTime = slot == null ? null : slot.getStartTime().plusMinutes(durationMinutes);
            boolean expired = endTime != null && !endTime.isAfter(LocalDateTime.now());
            boolean cancellable = !"CANCELLED".equals(reservation.getStatus()) && !expired;

            ReservationViewDTO dto = new ReservationViewDTO();
            dto.setId(reservation.getId());
            dto.setRoomId(reservation.getRoomId());
            dto.setRoomName(room == null ? null : room.getName());
            dto.setRoomLocation(room == null ? null : room.getLocation());
            dto.setTimeSlotId(reservation.getTimeSlotId());
            dto.setStartTime(slot == null ? null : slot.getStartTime());
            dto.setDurationMinutes(durationMinutes);
            dto.setEndTime(endTime);
            dto.setStatus(reservation.getStatus());
            dto.setCreateTime(reservation.getCreateTime());
            dto.setExpired(expired);
            dto.setCancellable(cancellable);
            return dto;
        }).toList();
    }

    @Override
    public List<Reservation> listByRoomId(Long roomId) {
        LambdaQueryWrapper<Reservation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Reservation::getRoomId, roomId);
        return reservationMapper.selectList(wrapper);
    }

    private List<TimeSlot> findReservableSlots(Long roomId, LocalDateTime startTime, int durationMinutes) {
        LocalDateTime endTime = startTime.plusMinutes(durationMinutes);
        LambdaQueryWrapper<TimeSlot> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TimeSlot::getRoomId, roomId)
                .eq(TimeSlot::getStatus, "FREE")
                .ge(TimeSlot::getStartTime, startTime)
                .lt(TimeSlot::getStartTime, endTime)
                .orderByAsc(TimeSlot::getStartTime);
        List<TimeSlot> slots = timeSlotMapper.selectList(wrapper);
        return isContinuousSlotSequence(slots, startTime, durationMinutes) ? slots : List.of();
    }

    private List<TimeSlot> findReservationSlots(Reservation reservation) {
        TimeSlot anchorSlot = timeSlotMapper.selectById(reservation.getTimeSlotId());
        if (anchorSlot == null || anchorSlot.getStartTime() == null) {
            return List.of();
        }

        int durationMinutes = resolveDurationMinutes(reservation, anchorSlot);
        LocalDateTime endTime = anchorSlot.getStartTime().plusMinutes(durationMinutes);
        LambdaQueryWrapper<TimeSlot> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TimeSlot::getRoomId, reservation.getRoomId())
                .ge(TimeSlot::getStartTime, anchorSlot.getStartTime())
                .lt(TimeSlot::getStartTime, endTime)
                .orderByAsc(TimeSlot::getStartTime);
        List<TimeSlot> slots = timeSlotMapper.selectList(wrapper);
        return isContinuousSlotSequence(slots, anchorSlot.getStartTime(), durationMinutes) ? slots : List.of(anchorSlot);
    }

    private boolean isContinuousSlotSequence(List<TimeSlot> slots, LocalDateTime expectedStartTime, int durationMinutes) {
        int expectedSlotCount = durationMinutes / BookingWindowUtils.SLOT_MINUTES;
        if (slots.size() != expectedSlotCount) {
            return false;
        }

        slots = slots.stream()
                .sorted(Comparator.comparing(TimeSlot::getStartTime))
                .toList();

        LocalDateTime cursor = expectedStartTime;
        for (TimeSlot slot : slots) {
            if (slot.getStartTime() == null || slot.getEndTime() == null) {
                return false;
            }
            if (!cursor.equals(slot.getStartTime())) {
                return false;
            }
            if (!slot.getEndTime().equals(slot.getStartTime().plusMinutes(BookingWindowUtils.SLOT_MINUTES))) {
                return false;
            }
            cursor = slot.getEndTime();
        }
        return cursor.equals(expectedStartTime.plusMinutes(durationMinutes));
    }

    private int resolveDurationMinutes(Reservation reservation, TimeSlot anchorSlot) {
        if (reservation.getDurationMinutes() != null && reservation.getDurationMinutes() > 0) {
            return reservation.getDurationMinutes();
        }
        if (anchorSlot == null || anchorSlot.getStartTime() == null || anchorSlot.getEndTime() == null) {
            return BookingWindowUtils.SLOT_MINUTES;
        }
        long durationMinutes = java.time.Duration.between(anchorSlot.getStartTime(), anchorSlot.getEndTime()).toMinutes();
        return durationMinutes <= 0 ? BookingWindowUtils.SLOT_MINUTES : (int) durationMinutes;
    }

    private LocalDateTime resolveReservationEndTime(Reservation reservation, TimeSlot anchorSlot) {
        if (anchorSlot == null || anchorSlot.getStartTime() == null) {
            return null;
        }
        return anchorSlot.getStartTime().plusMinutes(resolveDurationMinutes(reservation, anchorSlot));
    }
}
