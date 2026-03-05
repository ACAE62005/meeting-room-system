package com.example.meetingroom.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.meetingroom.entity.TimeSlot;
import com.example.meetingroom.mapper.TimeSlotMapper;
import com.example.meetingroom.service.TimeSlotService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TimeSlotServiceImpl implements TimeSlotService {

    private final TimeSlotMapper timeSlotMapper;

    @Override
    public List<TimeSlot> findAvailableTimeSlots(Long roomId, LocalDateTime startTime, LocalDateTime endTime) {
        LambdaQueryWrapper<TimeSlot> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TimeSlot::getRoomId, roomId)
                .eq(TimeSlot::getStatus, "FREE")
                .ge(startTime != null, TimeSlot::getStartTime, startTime)
                .le(endTime != null, TimeSlot::getEndTime, endTime)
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
