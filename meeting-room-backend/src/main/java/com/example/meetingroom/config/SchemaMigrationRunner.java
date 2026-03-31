package com.example.meetingroom.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.meetingroom.entity.Equipment;
import com.example.meetingroom.entity.MeetingRoom;
import com.example.meetingroom.entity.Reservation;
import com.example.meetingroom.entity.TimeSlot;
import com.example.meetingroom.mapper.EquipmentMapper;
import com.example.meetingroom.mapper.MeetingRoomMapper;
import com.example.meetingroom.mapper.ReservationMapper;
import com.example.meetingroom.mapper.TimeSlotMapper;
import com.example.meetingroom.service.TimeSlotRollingService;
import com.example.meetingroom.util.EquipmentNameUtils;
import com.example.meetingroom.util.BookingWindowUtils;
import com.example.meetingroom.util.TextEncodingUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class SchemaMigrationRunner {

    private final JdbcTemplate jdbcTemplate;
    private final EquipmentMapper equipmentMapper;
    private final MeetingRoomMapper meetingRoomMapper;
    private final ReservationMapper reservationMapper;
    private final TimeSlotMapper timeSlotMapper;
    private final TimeSlotRollingService timeSlotRollingService;

    @Bean
    public ApplicationRunner migrateLegacyReservationConstraint() {
        return args -> {
            ensureReservationDurationColumn();
            dropLegacyReservationTimeSlotUniqueConstraint();
            ensureReservationTimeSlotIndex();
            normalizeLegacyRoomText();
            normalizeLegacyEquipmentNames();
            backfillReservationDurationMinutes();
            rebuildUpcomingSlots();
        };
    }

    private void ensureReservationDurationColumn() {
        try {
            jdbcTemplate.execute("ALTER TABLE reservation ADD COLUMN IF NOT EXISTS duration_minutes INT NOT NULL DEFAULT 30");
        } catch (Exception ex) {
            log.debug("duration_minutes 字段已存在或当前数据库不支持 IF NOT EXISTS: {}", ex.getMessage());
        }
    }

    private void dropLegacyReservationTimeSlotUniqueConstraint() {
        try {
            jdbcTemplate.execute("ALTER TABLE reservation DROP CONSTRAINT IF EXISTS uk_reservation_time_slot");
        } catch (Exception ex) {
            try {
                jdbcTemplate.execute("ALTER TABLE reservation DROP INDEX uk_reservation_time_slot");
            } catch (Exception dropIndexEx) {
                log.debug("旧的预约唯一索引不存在或无需处理: {}", dropIndexEx.getMessage());
            }
            log.debug("删除旧的预约唯一约束时跳过: {}", ex.getMessage());
        }
    }

    private void ensureReservationTimeSlotIndex() {
        try {
            jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS idx_reservation_time_slot ON reservation (time_slot_id)");
        } catch (Exception ex) {
            log.debug("预约时间段索引已存在或当前数据库不支持 IF NOT EXISTS: {}", ex.getMessage());
        }
    }

    private void normalizeLegacyRoomText() {
        List<MeetingRoom> roomList = meetingRoomMapper.selectList(null);
        for (MeetingRoom room : roomList) {
            String normalizedName = TextEncodingUtils.repairUtf8Mojibake(room.getName());
            String normalizedLocation = TextEncodingUtils.repairUtf8Mojibake(room.getLocation());
            if (!Objects.equals(normalizedName, room.getName())
                    || !Objects.equals(normalizedLocation, room.getLocation())) {
                room.setName(normalizedName);
                room.setLocation(normalizedLocation);
                meetingRoomMapper.updateById(room);
            }
        }
    }

    private void normalizeLegacyEquipmentNames() {
        LambdaQueryWrapper<Equipment> wrapper = new LambdaQueryWrapper<>();
        List<Equipment> equipmentList = equipmentMapper.selectList(wrapper);
        for (Equipment equipment : equipmentList) {
            String repairedName = TextEncodingUtils.repairUtf8Mojibake(equipment.getEquipmentName());
            String normalizedName = EquipmentNameUtils.toDisplayName(repairedName);
            if (normalizedName != null && !normalizedName.equals(equipment.getEquipmentName())) {
                equipment.setEquipmentName(normalizedName);
                equipmentMapper.updateById(equipment);
            }
        }
    }

    private void backfillReservationDurationMinutes() {
        List<Reservation> reservations = reservationMapper.selectList(null);
        if (reservations.isEmpty()) {
            return;
        }

        List<Long> slotIds = reservations.stream()
                .map(Reservation::getTimeSlotId)
                .distinct()
                .toList();
        Map<Long, TimeSlot> slotMap = timeSlotMapper.selectBatchIds(slotIds).stream()
                .collect(Collectors.toMap(TimeSlot::getId, Function.identity()));

        for (Reservation reservation : reservations) {
            if (reservation.getDurationMinutes() != null && reservation.getDurationMinutes() > 0) {
                continue;
            }

            TimeSlot slot = slotMap.get(reservation.getTimeSlotId());
            int durationMinutes = BookingWindowUtils.SLOT_MINUTES;
            if (slot != null && slot.getStartTime() != null && slot.getEndTime() != null) {
                durationMinutes = (int) Duration.between(slot.getStartTime(), slot.getEndTime()).toMinutes();
            }
            if (durationMinutes <= 0 || durationMinutes % BookingWindowUtils.SLOT_MINUTES != 0) {
                durationMinutes = BookingWindowUtils.SLOT_MINUTES;
            }
            reservation.setDurationMinutes(durationMinutes);
            reservationMapper.updateById(reservation);
        }
    }

    private void rebuildUpcomingSlots() {
        List<Long> roomIds = meetingRoomMapper.selectList(null).stream()
                .map(MeetingRoom::getId)
                .toList();
        if (roomIds.isEmpty()) {
            return;
        }
        timeSlotRollingService.ensureUpcomingSlots(roomIds);
    }
}
