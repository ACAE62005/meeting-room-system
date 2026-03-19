package com.example.meetingroom.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.meetingroom.entity.Reservation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ReservationMapper extends BaseMapper<Reservation> {

    @Select("SELECT * FROM reservation WHERE user_id = #{userId} ORDER BY create_time DESC")
    List<Reservation> findByUserId(@Param("userId") Long userId);

    @Select("SELECT * FROM reservation WHERE time_slot_id = #{timeSlotId} LIMIT 1")
    Reservation findByTimeSlotId(@Param("timeSlotId") Long timeSlotId);

    @Select("SELECT COUNT(1) > 0 FROM reservation WHERE time_slot_id = #{timeSlotId} AND status <> 'CANCELLED'")
    Boolean existsByTimeSlotId(@Param("timeSlotId") Long timeSlotId);
}
