package com.example.meetingroom.controller;

import com.example.meetingroom.common.ApiResponse;
import com.example.meetingroom.dto.RoomRecommendationDTO;
import com.example.meetingroom.dto.RoomSearchDTO;
import com.example.meetingroom.entity.MeetingRoom;
import com.example.meetingroom.service.MeetingRoomService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
@Validated
public class RoomController {

    private final MeetingRoomService meetingRoomService;

    @GetMapping
    public ApiResponse<List<MeetingRoom>> listRooms(@RequestParam(required = false) @Min(1) Integer requiredCapacity) {
        return ApiResponse.success(meetingRoomService.listAvailableRooms(requiredCapacity));
    }

    @GetMapping("/{id}")
    public ApiResponse<MeetingRoom> getRoomDetail(@PathVariable @Min(1) Long id) {
        return ApiResponse.success(meetingRoomService.getRoomDetail(id));
    }

    @PostMapping("/recommend")
    public ApiResponse<List<RoomRecommendationDTO>> recommendRooms(@RequestBody(required = false) @Valid RoomSearchDTO query) {
        return ApiResponse.success(meetingRoomService.recommendRooms(query));
    }
}
