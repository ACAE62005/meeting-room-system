package com.example.meetingroom.util;

import com.example.meetingroom.common.AuthException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public final class BookingWindowUtils {

    public static final int MAX_ADVANCE_DAYS = 3;
    public static final int SLOT_MINUTES = 30;

    private BookingWindowUtils() {
    }

    public static LocalDate latestBookableDate() {
        return LocalDate.now().plusDays(MAX_ADVANCE_DAYS);
    }

    public static LocalDateTime latestBookableDateTime() {
        return LocalDateTime.of(latestBookableDate(), LocalTime.MAX);
    }

    public static LocalDateTime normalizeQueryStart(LocalDateTime requestedStart) {
        LocalDateTime now = LocalDateTime.now();
        if (requestedStart == null || requestedStart.isBefore(now)) {
            return now;
        }
        return requestedStart;
    }

    public static LocalDateTime normalizeQueryEnd(LocalDateTime requestedEnd) {
        LocalDateTime latest = latestBookableDateTime();
        if (requestedEnd == null || requestedEnd.isAfter(latest)) {
            return latest;
        }
        return requestedEnd;
    }

    public static void validateAvailabilityRange(LocalDateTime requestedStart, LocalDateTime requestedEnd) {
        LocalDateTime latest = latestBookableDateTime();
        if ((requestedStart != null && requestedStart.isAfter(latest))
                || (requestedEnd != null && requestedEnd.isAfter(latest))) {
            throw new AuthException(400, "最多只能查询未来3天内的空闲时段");
        }
    }

    public static void validateReservableSlot(LocalDateTime slotStartTime) {
        LocalDateTime now = LocalDateTime.now();
        if (slotStartTime == null) {
            throw new AuthException(400, "预约时段不存在");
        }
        if (!slotStartTime.isAfter(now)) {
            throw new AuthException(400, "只能预约当前时间之后的时段");
        }
        if (slotStartTime.toLocalDate().isAfter(latestBookableDate())) {
            throw new AuthException(400, "最多只能提前3天预约会议室");
        }
    }

    public static int normalizeDurationMinutes(Integer durationMinutes) {
        if (durationMinutes == null) {
            return SLOT_MINUTES;
        }
        if (durationMinutes <= 0 || durationMinutes % SLOT_MINUTES != 0) {
            throw new AuthException(400, "预约时长必须是30分钟的整数倍");
        }
        return durationMinutes;
    }
}
