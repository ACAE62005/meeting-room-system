package com.example.meetingroom.service;

import com.example.meetingroom.dto.RoomSearchDTO;
import com.example.meetingroom.entity.MeetingRoom;

import java.util.List;

public interface MeetingRoomService {

    MeetingRoom getRoomDetail(Long roomId);

    List<MeetingRoom> listAvailableRooms(Integer requiredCapacity);

    List<MeetingRoom> recommendRooms(RoomSearchDTO query);
}
