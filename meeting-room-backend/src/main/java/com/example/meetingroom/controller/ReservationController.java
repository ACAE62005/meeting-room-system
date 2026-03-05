package com.example.meetingroom.controller;

import com.example.meetingroom.common.ApiResponse;
import com.example.meetingroom.dto.ReservationCreateDTO;
import com.example.meetingroom.service.ReservationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
@Validated
public class ReservationController {

    private final ReservationService reservationService;

    @PostMapping
    public ApiResponse<Boolean> create(@RequestBody @Valid ReservationCreateDTO command) {
        return ApiResponse.success(reservationService.createReservation(command));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Boolean> cancel(@PathVariable @Min(1) Long id) {
        return ApiResponse.success(reservationService.cancelReservation(id));
    }
}
