package com.example.meetingroom.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.meetingroom.dto.RoomSearchDTO;
import com.example.meetingroom.entity.Room;
import com.example.meetingroom.mapper.RoomMapper;
import com.example.meetingroom.service.RoomService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RoomServiceImpl implements RoomService {

    private final RoomMapper roomMapper;

    @Override
    public List<Room> searchRooms(RoomSearchDTO query) {
        LambdaQueryWrapper<Room> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(query.getKeyword() != null && !query.getKeyword().isBlank(), Room::getName, query.getKeyword())
                .ge(query.getCapacity() != null, Room::getCapacity, query.getCapacity());

        if (query.getRequiredEquipment() != null) {
            for (String equipment : query.getRequiredEquipment()) {
                wrapper.like(equipment != null && !equipment.isBlank(), Room::getEquipment, equipment);
            }
        }

        return roomMapper.selectList(wrapper);
    }

    @Override
    public Room getRoomDetail(Long roomId) {
        return roomMapper.selectById(roomId);
    }

    @Override
    public List<Room> recommendRooms(RoomSearchDTO query) {
        List<Room> candidates = searchRooms(query);
        List<RoomScore> scored = new ArrayList<>();

        for (Room room : candidates) {
            scored.add(new RoomScore(room, calculateScore(room, query)));
        }

        scored.sort(Comparator.comparingInt(RoomScore::score).reversed());
        return scored.stream().limit(3).map(RoomScore::room).toList();
    }

    private int calculateScore(Room room, RoomSearchDTO query) {
        int score = 0;

        if (query.getCapacity() != null && room.getCapacity() != null) {
            int diff = Math.abs(room.getCapacity() - query.getCapacity());
            score += Math.max(0, 60 - diff * 5);
        }

        if (query.getStartTime() != null && room.getOpenTime() != null) {
            LocalTime target = query.getStartTime().toLocalTime();
            int hourDiff = Math.abs(target.getHour() - room.getOpenTime().getHour());
            score += Math.max(0, 25 - hourDiff * 3);
        }

        if (query.getRequiredEquipment() != null && room.getEquipment() != null) {
            for (String equipment : query.getRequiredEquipment()) {
                if (equipment != null && !equipment.isBlank() && room.getEquipment().contains(equipment)) {
                    score += 10;
                }
            }
        }

        return score;
    }

    private record RoomScore(Room room, int score) {
    }
}
