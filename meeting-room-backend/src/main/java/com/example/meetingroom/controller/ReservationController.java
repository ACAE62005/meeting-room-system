package com.example.meetingroom.controller;

import com.example.meetingroom.common.ApiResponse;
import com.example.meetingroom.dto.ReservationCreateDTO;
import com.example.meetingroom.dto.ReservationViewDTO;
import com.example.meetingroom.service.ReservationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
@Validated
public class ReservationController {

    private final ReservationService reservationService;

    @PostMapping
    public ApiResponse<Boolean> create(HttpServletRequest request, @RequestBody @Valid ReservationCreateDTO command) {
        Object currentUserIdAttr = request.getAttribute("currentUserId");
        Long currentUserId = currentUserIdAttr instanceof Number ? ((Number) currentUserIdAttr).longValue() : null;
        return ApiResponse.success(reservationService.createReservation(currentUserId, command));
    }

    @GetMapping("/mine")
    public ApiResponse<List<ReservationViewDTO>> mine(HttpServletRequest request) {
        Object currentUserIdAttr = request.getAttribute("currentUserId");
        Long currentUserId = currentUserIdAttr instanceof Number ? ((Number) currentUserIdAttr).longValue() : null;
        return ApiResponse.success(reservationService.listCurrentUserReservations(currentUserId));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Boolean> cancel(HttpServletRequest request, @PathVariable @Min(1) Long id) {
        Object currentUserIdAttr = request.getAttribute("currentUserId");
        Long currentUserId = currentUserIdAttr instanceof Number ? ((Number) currentUserIdAttr).longValue() : null;
        Object currentUserRoleAttr = request.getAttribute("currentUserRole");
        String currentUserRole = currentUserRoleAttr == null ? null : currentUserRoleAttr.toString();
        return ApiResponse.success(reservationService.cancelReservation(id, currentUserId, currentUserRole));
    }

    @DeleteMapping("/{id}/record")
    public ApiResponse<Boolean> deleteRecord(HttpServletRequest request, @PathVariable @Min(1) Long id) {
        Object currentUserIdAttr = request.getAttribute("currentUserId");
        Long currentUserId = currentUserIdAttr instanceof Number ? ((Number) currentUserIdAttr).longValue() : null;
        Object currentUserRoleAttr = request.getAttribute("currentUserRole");
        String currentUserRole = currentUserRoleAttr == null ? null : currentUserRoleAttr.toString();
        return ApiResponse.success(reservationService.deleteReservationRecord(id, currentUserId, currentUserRole));
    }
}
