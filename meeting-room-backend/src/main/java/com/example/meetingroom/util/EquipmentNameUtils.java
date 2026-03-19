package com.example.meetingroom.util;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class EquipmentNameUtils {

    private static final Map<String, String> DISPLAY_NAME_MAP = new LinkedHashMap<>();
    private static final Map<String, String> ALIAS_TO_DISPLAY_MAP = new LinkedHashMap<>();

    static {
        DISPLAY_NAME_MAP.put("projector", "投影仪");
        DISPLAY_NAME_MAP.put("whiteboard", "白板");
        DISPLAY_NAME_MAP.put("monitor", "显示器");
        DISPLAY_NAME_MAP.put("video conference", "视频会议");
        DISPLAY_NAME_MAP.put("microphone", "麦克风");
        DISPLAY_NAME_MAP.put("speakerphone", "会议电话");
        DISPLAY_NAME_MAP.put("tv screen", "电视大屏");

        registerAliases("投影仪", "projector");
        registerAliases("白板", "whiteboard");
        registerAliases("显示器", "monitor", "display", "screen");
        registerAliases("视频会议", "video conference", "video-conference");
        registerAliases("麦克风", "microphone", "mic");
        registerAliases("会议电话", "speakerphone", "conference phone");
        registerAliases("电视大屏", "tv screen", "tv", "large screen");
    }

    private EquipmentNameUtils() {
    }

    public static String toDisplayName(String equipmentName) {
        if (equipmentName == null) {
            return null;
        }
        String trimmed = equipmentName.trim();
        if (trimmed.isBlank()) {
            return "";
        }
        return ALIAS_TO_DISPLAY_MAP.getOrDefault(normalizeKey(trimmed), trimmed);
    }

    public static String toCanonicalKey(String equipmentName) {
        return normalizeKey(toDisplayName(equipmentName));
    }

    public static List<String> normalizeDisplayNames(List<String> equipmentNames) {
        if (equipmentNames == null || equipmentNames.isEmpty()) {
            return List.of();
        }
        return equipmentNames.stream()
                .filter(Objects::nonNull)
                .map(EquipmentNameUtils::toDisplayName)
                .filter(item -> item != null && !item.isBlank())
                .distinct()
                .toList();
    }

    private static void registerAliases(String displayName, String... aliases) {
        ALIAS_TO_DISPLAY_MAP.put(normalizeKey(displayName), displayName);
        for (String alias : aliases) {
            ALIAS_TO_DISPLAY_MAP.put(normalizeKey(alias), displayName);
        }
    }

    private static String normalizeKey(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
