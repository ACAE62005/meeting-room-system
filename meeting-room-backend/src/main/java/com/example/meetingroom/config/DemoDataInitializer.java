package com.example.meetingroom.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.meetingroom.entity.Equipment;
import com.example.meetingroom.entity.MeetingRoom;
import com.example.meetingroom.entity.Reservation;
import com.example.meetingroom.entity.TimeSlot;
import com.example.meetingroom.entity.User;
import com.example.meetingroom.mapper.EquipmentMapper;
import com.example.meetingroom.mapper.MeetingRoomMapper;
import com.example.meetingroom.mapper.ReservationMapper;
import com.example.meetingroom.mapper.TimeSlotMapper;
import com.example.meetingroom.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Configuration
@RequiredArgsConstructor
public class DemoDataInitializer {

    private final UserMapper userMapper;
    private final MeetingRoomMapper meetingRoomMapper;
    private final EquipmentMapper equipmentMapper;
    private final TimeSlotMapper timeSlotMapper;
    private final ReservationMapper reservationMapper;
    private final BCryptPasswordEncoder passwordEncoder;

    @Bean
    public ApplicationRunner initDemoData() {
        return args -> {
            initUsersIfNeeded();
            initRoomsIfNeeded();
        };
    }

    private void initUsersIfNeeded() {
        Long count = userMapper.selectCount(null);
        if (count != null && count > 0) {
            return;
        }

        insertUser("admin", "123456", "ADMIN");
        insertUser("teacher1", "123456", "USER");
        insertUser("teacher2", "123456", "USER");
        insertUser("student1", "123456", "USER");
    }

    private void initRoomsIfNeeded() {
        Long count = meetingRoomMapper.selectCount(null);
        if (count != null && count > 0) {
            return;
        }

        User teacher = userMapper.findByUsername("teacher1");
        LocalDate today = LocalDate.now();

        MeetingRoom room1 = insertRoom("行政楼 301", 12, "行政楼 3 层", "AVAILABLE");
        insertEquipment(room1.getId(), "投影仪", "白板");
        TimeSlot room1Slot1 = insertSlot(room1.getId(), today, 9, 0, 10, 0, "FREE");
        insertSlot(room1.getId(), today, 10, 0, 11, 0, "FREE");
        insertSlot(room1.getId(), today, 14, 0, 15, 0, "FREE");

        MeetingRoom room2 = insertRoom("图书馆研讨室 A", 8, "图书馆 2 层", "AVAILABLE");
        insertEquipment(room2.getId(), "白板", "显示器");
        insertSlot(room2.getId(), today, 8, 30, 9, 30, "FREE");
        insertSlot(room2.getId(), today, 10, 0, 11, 0, "FREE");
        insertSlot(room2.getId(), today, 15, 0, 16, 0, "FREE");

        MeetingRoom room3 = insertRoom("信息楼 507", 24, "信息楼 5 层", "AVAILABLE");
        insertEquipment(room3.getId(), "投影仪", "视频会议", "显示器");
        insertSlot(room3.getId(), today, 9, 0, 10, 30, "FREE");
        insertSlot(room3.getId(), today, 13, 30, 15, 0, "FREE");
        insertSlot(room3.getId(), today, 15, 30, 17, 0, "FREE");

        MeetingRoom room4 = insertRoom("创新中心路演室", 40, "创新中心 1 层", "AVAILABLE");
        insertEquipment(room4.getId(), "投影仪", "麦克风", "会议电话", "电视大屏");
        TimeSlot room4Booked = insertSlot(room4.getId(), today, 9, 0, 11, 0, "BOOKED");
        insertSlot(room4.getId(), today, 14, 0, 16, 0, "FREE");
        insertSlot(room4.getId(), today.plusDays(1), 9, 0, 11, 0, "FREE");

        MeetingRoom room5 = insertRoom("教师发展培训室", 30, "综合楼 4 层", "AVAILABLE");
        insertEquipment(room5.getId(), "投影仪", "视频会议", "白板");
        TimeSlot room5Booked = insertSlot(room5.getId(), today, 8, 0, 10, 0, "BOOKED");
        insertSlot(room5.getId(), today, 10, 30, 12, 0, "FREE");
        insertSlot(room5.getId(), today, 15, 0, 17, 0, "FREE");

        insertRoom("设备维护室", 16, "综合楼 1 层", "MAINTENANCE");

        if (teacher != null) {
            insertReservation(teacher.getId(), room4.getId(), room4Booked.getId(), "CONFIRMED");
            insertReservation(teacher.getId(), room5.getId(), room5Booked.getId(), "CONFIRMED");
            insertReservation(teacher.getId(), room1.getId(), room1Slot1.getId(), "CANCELLED");
        }
    }

    private void insertUser(String username, String rawPassword, String role) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        user.setCreateTime(LocalDateTime.now());
        userMapper.insert(user);
    }

    private MeetingRoom insertRoom(String name, Integer capacity, String location, String status) {
        MeetingRoom room = new MeetingRoom();
        room.setName(name);
        room.setCapacity(capacity);
        room.setLocation(location);
        room.setStatus(status);
        meetingRoomMapper.insert(room);
        return room;
    }

    private void insertEquipment(Long roomId, String... equipmentNames) {
        for (String equipmentName : equipmentNames) {
            Equipment equipment = new Equipment();
            equipment.setRoomId(roomId);
            equipment.setEquipmentName(equipmentName);
            equipmentMapper.insert(equipment);
        }
    }

    private TimeSlot insertSlot(Long roomId,
                                LocalDate date,
                                int startHour,
                                int startMinute,
                                int endHour,
                                int endMinute,
                                String status) {
        TimeSlot slot = new TimeSlot();
        slot.setRoomId(roomId);
        slot.setStartTime(LocalDateTime.of(date, LocalTime.of(startHour, startMinute)));
        slot.setEndTime(LocalDateTime.of(date, LocalTime.of(endHour, endMinute)));
        slot.setStatus(status);
        timeSlotMapper.insert(slot);
        return slot;
    }

    private void insertReservation(Long userId, Long roomId, Long timeSlotId, String status) {
        Reservation reservation = new Reservation();
        reservation.setUserId(userId);
        reservation.setRoomId(roomId);
        reservation.setTimeSlotId(timeSlotId);
        reservation.setStatus(status);
        reservation.setCreateTime(LocalDateTime.now());
        reservationMapper.insert(reservation);
    }
}
