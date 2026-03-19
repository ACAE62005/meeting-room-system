package com.example.meetingroom.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.meetingroom.entity.Equipment;
import com.example.meetingroom.mapper.EquipmentMapper;
import com.example.meetingroom.util.EquipmentNameUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class SchemaMigrationRunner {

    private final JdbcTemplate jdbcTemplate;
    private final EquipmentMapper equipmentMapper;

    @Bean
    public ApplicationRunner migrateLegacyReservationConstraint() {
        return args -> {
            dropLegacyReservationTimeSlotUniqueConstraint();
            ensureReservationTimeSlotIndex();
            normalizeLegacyEquipmentNames();
        };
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

    private void normalizeLegacyEquipmentNames() {
        LambdaQueryWrapper<Equipment> wrapper = new LambdaQueryWrapper<>();
        List<Equipment> equipmentList = equipmentMapper.selectList(wrapper);
        for (Equipment equipment : equipmentList) {
            String normalizedName = EquipmentNameUtils.toDisplayName(equipment.getEquipmentName());
            if (normalizedName != null && !normalizedName.equals(equipment.getEquipmentName())) {
                equipment.setEquipmentName(normalizedName);
                equipmentMapper.updateById(equipment);
            }
        }
    }
}
