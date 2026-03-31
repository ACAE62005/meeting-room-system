package com.example.meetingroom.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class ReservationCreateDTO {

    @NotNull
    @Positive(message = "roomId must be positive")
    private Long roomId;

    @NotNull
    @Positive(message = "timeSlotId must be positive")
    private Long timeSlotId;

    @Positive(message = "durationMinutes must be positive")
    private Integer durationMinutes;

    @Pattern(regexp = "PENDING|CONFIRMED|CANCELLED", message = "status must be PENDING, CONFIRMED or CANCELLED")
    private String status;
}
