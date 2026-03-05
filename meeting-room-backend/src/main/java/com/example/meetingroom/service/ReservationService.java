package com.example.meetingroom.service;

import com.example.meetingroom.dto.ReservationCreateDTO;
import com.example.meetingroom.entity.Reservation;

import java.util.List;

public interface ReservationService {

    Boolean createReservation(ReservationCreateDTO command);

    Boolean cancelReservation(Long reservationId);

    List<Reservation> listByRoomId(Long roomId);
}
