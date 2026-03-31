package com.example.meetingroom.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class RoomRecommendationDTO {

    private Long roomId;

    private String roomName;

    private Integer capacity;

    private String location;

    private String status;

    private Integer totalScore;

    private Integer capacityScore;

    private Integer timeScore;

    private Integer equipmentScore;

    private Integer bonusScore;

    private Integer availableSlotCount;

    private Integer matchedEquipmentCount;

    private Integer requiredEquipmentCount;

    private Boolean fullConditionMatched;

    private List<String> matchedEquipment;

    private List<String> roomEquipment;

    private Long recommendedTimeSlotId;

    private LocalDateTime recommendedStartTime;

    private LocalDateTime recommendedEndTime;

    private String recommendationReason;
}
