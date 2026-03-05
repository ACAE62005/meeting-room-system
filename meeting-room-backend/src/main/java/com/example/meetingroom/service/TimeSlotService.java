package com.example.meetingroom.service;

import com.example.meetingroom.entity.TimeSlot;

import java.time.LocalDateTime;
import java.util.List;

public interface TimeSlotService {

    List<TimeSlot> findAvailableTimeSlots(Long roomId, LocalDateTime startTime, LocalDateTime endTime);

    boolean occupyTimeSlot(Long timeSlotId);

    boolean releaseTimeSlot(Long timeSlotId);
}
