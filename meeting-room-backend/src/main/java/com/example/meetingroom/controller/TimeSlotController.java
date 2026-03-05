package com.example.meetingroom.controller;

import com.example.meetingroom.common.ApiResponse;
import com.example.meetingroom.entity.TimeSlot;
import com.example.meetingroom.service.TimeSlotService;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/timeslots")
@RequiredArgsConstructor
@Validated
public class TimeSlotController {

    private final TimeSlotService timeSlotService;

    @GetMapping("/{roomId}")
    public ApiResponse<List<TimeSlot>> listRoomTimeSlots(
            @PathVariable @Min(1) Long roomId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime) {

        if (startTime != null && endTime != null && !endTime.isAfter(startTime)) {
            return ApiResponse.fail(400, "endTime must be after startTime");
        }

        return ApiResponse.success(timeSlotService.findAvailableTimeSlots(roomId, startTime, endTime));
    }
}
