package com.example.meetingroom.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ReservationViewDTO {

    private Long id;

    private Long roomId;

    private String roomName;

    private String roomLocation;

    private Long timeSlotId;

    private Integer durationMinutes;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private String status;

    private LocalDateTime createTime;

    private Boolean cancellable;

    private Boolean expired;
}
