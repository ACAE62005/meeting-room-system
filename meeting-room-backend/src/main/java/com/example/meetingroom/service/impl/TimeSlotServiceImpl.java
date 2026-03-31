package com.example.meetingroom.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.meetingroom.entity.MeetingRoom;
import com.example.meetingroom.entity.TimeSlot;
import com.example.meetingroom.mapper.MeetingRoomMapper;
import com.example.meetingroom.mapper.TimeSlotMapper;
import com.example.meetingroom.service.TimeSlotRollingService;
import com.example.meetingroom.service.TimeSlotService;
import com.example.meetingroom.util.BookingWindowUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TimeSlotServiceImpl implements TimeSlotService {

    private final TimeSlotMapper timeSlotMapper;
    private final MeetingRoomMapper meetingRoomMapper;
    private final TimeSlotRollingService timeSlotRollingService;

    @Override
    public List<TimeSlot> findAvailableTimeSlots(Long roomId, LocalDateTime startTime, LocalDateTime endTime) {
        MeetingRoom room = meetingRoomMapper.selectById(roomId);
        if (room == null || !"AVAILABLE".equalsIgnoreCase(room.getStatus())) {
            return List.of();
        }

        BookingWindowUtils.validateAvailabilityRange(startTime, endTime);
        timeSlotRollingService.ensureUpcomingSlots(roomId);

        LocalDateTime normalizedStartTime = BookingWindowUtils.normalizeQueryStart(startTime);
        LocalDateTime normalizedEndTime = BookingWindowUtils.normalizeQueryEnd(endTime);
        if (!normalizedEndTime.isAfter(normalizedStartTime)) {
            return List.of();
        }

        LambdaQueryWrapper<TimeSlot> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TimeSlot::getRoomId, roomId)
                .eq(TimeSlot::getStatus, "FREE")
                .ge(TimeSlot::getStartTime, normalizedStartTime)
                .le(TimeSlot::getEndTime, normalizedEndTime)
                .orderByAsc(TimeSlot::getStartTime);
        return timeSlotMapper.selectList(wrapper);
    }

    @Override
    public boolean occupyTimeSlot(Long timeSlotId) {
        TimeSlot timeSlot = timeSlotMapper.selectById(timeSlotId);
        if (timeSlot == null || !"FREE".equals(timeSlot.getStatus())) {
            return false;
        }
        timeSlot.setStatus("BOOKED");
        return timeSlotMapper.updateById(timeSlot) > 0;
    }

    @Override
    public boolean releaseTimeSlot(Long timeSlotId) {
        TimeSlot timeSlot = timeSlotMapper.selectById(timeSlotId);
        if (timeSlot == null || "FREE".equals(timeSlot.getStatus())) {
            return false;
        }
        timeSlot.setStatus("FREE");
        return timeSlotMapper.updateById(timeSlot) > 0;
    }
}
