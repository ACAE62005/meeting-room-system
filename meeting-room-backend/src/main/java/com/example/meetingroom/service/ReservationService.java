package com.example.meetingroom.service;

import com.example.meetingroom.dto.ReservationCreateDTO;
import com.example.meetingroom.dto.ReservationViewDTO;
import com.example.meetingroom.entity.Reservation;

import java.util.List;

public interface ReservationService {

    Boolean createReservation(Long currentUserId, ReservationCreateDTO command);

    Boolean cancelReservation(Long reservationId, Long currentUserId, String currentUserRole);

    Boolean deleteReservationRecord(Long reservationId, Long currentUserId, String currentUserRole);

    List<ReservationViewDTO> listCurrentUserReservations(Long currentUserId);

    List<Reservation> listByRoomId(Long roomId);
}
