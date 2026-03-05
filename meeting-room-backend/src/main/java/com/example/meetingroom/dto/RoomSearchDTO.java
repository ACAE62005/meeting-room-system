package com.example.meetingroom.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class RoomSearchDTO {

    private String keyword;
    private Integer capacity;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private List<String> requiredEquipment;
}
