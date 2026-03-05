package com.example.meetingroom.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.meetingroom.dto.ReservationCreateDTO;
import com.example.meetingroom.entity.Reservation;
import com.example.meetingroom.entity.TimeSlot;
import com.example.meetingroom.mapper.ReservationMapper;
import com.example.meetingroom.mapper.TimeSlotMapper;
import com.example.meetingroom.service.ReservationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReservationServiceImpl implements ReservationService {

    private final ReservationMapper reservationMapper;
    private final TimeSlotMapper timeSlotMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean createReservation(ReservationCreateDTO command) {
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

        Reservation reservation = new Reservation();
        reservation.setUserId(command.getUserId());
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
    public Boolean cancelReservation(Long reservationId) {
        Reservation reservation = reservationMapper.selectById(reservationId);
        if (reservation == null || "CANCELLED".equals(reservation.getStatus())) {
            return false;
        }

        reservation.setStatus("CANCELLED");
        int updated = reservationMapper.updateById(reservation);
        if (updated <= 0) {
            return false;
        }

        TimeSlot timeSlot = timeSlotMapper.selectById(reservation.getTimeSlotId());
        if (timeSlot == null) {
            return false;
        }

        timeSlot.setStatus("FREE");
        return timeSlotMapper.updateById(timeSlot) > 0;
    }

    @Override
    public List<Reservation> listByRoomId(Long roomId) {
        LambdaQueryWrapper<Reservation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Reservation::getRoomId, roomId);
        return reservationMapper.selectList(wrapper);
    }
}
