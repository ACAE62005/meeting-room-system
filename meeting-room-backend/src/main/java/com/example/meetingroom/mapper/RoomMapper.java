package com.example.meetingroom.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.meetingroom.entity.Room;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface RoomMapper extends BaseMapper<Room> {
}
