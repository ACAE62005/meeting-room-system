package com.example.meetingroom.service;

import com.example.meetingroom.dto.RoomSearchDTO;
import com.example.meetingroom.entity.Room;

import java.util.List;

public interface RoomService {

    List<Room> searchRooms(RoomSearchDTO query);

    Room getRoomDetail(Long roomId);

    List<Room> recommendRooms(RoomSearchDTO query);
}
