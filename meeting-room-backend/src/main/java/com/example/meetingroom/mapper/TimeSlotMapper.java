package com.example.meetingroom.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.meetingroom.entity.TimeSlot;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface TimeSlotMapper extends BaseMapper<TimeSlot> {

    @Select("""
            SELECT *
            FROM time_slot
            WHERE room_id = #{roomId}
              AND status = 'FREE'
              AND start_time >= #{startTime}
              AND end_time <= #{endTime}
            ORDER BY start_time
            """)
    List<TimeSlot> findFreeSlots(@Param("roomId") Long roomId,
                                 @Param("startTime") LocalDateTime startTime,
                                 @Param("endTime") LocalDateTime endTime);
}
