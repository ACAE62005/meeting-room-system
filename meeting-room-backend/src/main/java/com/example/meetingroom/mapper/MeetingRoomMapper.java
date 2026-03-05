package com.example.meetingroom.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.meetingroom.entity.MeetingRoom;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface MeetingRoomMapper extends BaseMapper<MeetingRoom> {

    @Select("SELECT * FROM meeting_room WHERE status = 'AVAILABLE' AND capacity >= #{capacity} ORDER BY capacity ASC")
    List<MeetingRoom> findAvailableByCapacity(@Param("capacity") Integer capacity);
}
