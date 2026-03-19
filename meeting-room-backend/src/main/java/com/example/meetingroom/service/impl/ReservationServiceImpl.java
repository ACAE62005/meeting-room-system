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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean createReservation(Long currentUserId, ReservationCreateDTO command) {
        if (currentUserId == null || currentUserId <= 0) {
            return false;
        }
        TimeSlot timeSlot = timeSlotMapper.selectById(command.getTimeSlotId());
        if (timeSlot == null) {
            return false;
        }
        if (!timeSlot.getRoomId().equals(command.getRoomId()) || !"FREE".equals(timeSlot.getStatus())) {
            return false;
        }
        if (Boolean.TRUE.equals(reservationMapper.existsByTimeSlotId(command.getTimeSlotId()))) {
            return false;
        }

        Reservation existingReservation = reservationMapper.findByTimeSlotId(command.getTimeSlotId());
        if (existingReservation != null) {
            if (!"CANCELLED".equals(existingReservation.getStatus())) {
                return false;
            }

            existingReservation.setUserId(currentUserId);
            existingReservation.setRoomId(command.getRoomId());
            existingReservation.setCreateTime(LocalDateTime.now());
            existingReservation.setStatus(command.getStatus() == null || command.getStatus().isBlank() ? "CONFIRMED" : command.getStatus());

            int updated = reservationMapper.updateById(existingReservation);
            if (updated <= 0) {
                return false;
            }

            timeSlot.setStatus("BOOKED");
            return timeSlotMapper.updateById(timeSlot) > 0;
        }

        Reservation reservation = new Reservation();
        reservation.setUserId(currentUserId);
        reservation.setRoomId(command.getRoomId());
        reservation.setTimeSlotId(command.getTimeSlotId());
        reservation.setCreateTime(LocalDateTime.now());
        reservation.setStatus(command.getStatus() == null || command.getStatus().isBlank() ? "CONFIRMED" : command.getStatus());

        int inserted = reservationMapper.insert(reservation);
        if (inserted <= 0) {
            return false;
        }

        timeSlot.setStatus("BOOKED");
        return timeSlotMapper.updateById(timeSlot) > 0;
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

        reservation.setStatus("CANCELLED");
        int updated = reservationMapper.updateById(reservation);
        if (updated <= 0) {
            return false;
        }

        TimeSlot timeSlot = timeSlotMapper.selectById(reservation.getTimeSlotId());
        if (timeSlot == null) {
            return true;
        }

        if ("FREE".equals(timeSlot.getStatus())) {
            return true;
        }

        timeSlot.setStatus("FREE");
        return timeSlotMapper.updateById(timeSlot) > 0;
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

            ReservationViewDTO dto = new ReservationViewDTO();
            dto.setId(reservation.getId());
            dto.setRoomId(reservation.getRoomId());
            dto.setRoomName(room == null ? null : room.getName());
            dto.setRoomLocation(room == null ? null : room.getLocation());
            dto.setTimeSlotId(reservation.getTimeSlotId());
            dto.setStartTime(slot == null ? null : slot.getStartTime());
            dto.setEndTime(slot == null ? null : slot.getEndTime());
            dto.setStatus(reservation.getStatus());
            dto.setCreateTime(reservation.getCreateTime());
            return dto;
        }).toList();
    }

    @Override
    public List<Reservation> listByRoomId(Long roomId) {
        LambdaQueryWrapper<Reservation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Reservation::getRoomId, roomId);
        return reservationMapper.selectList(wrapper);
    }
}
