package com.example.meetingroom.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.meetingroom.common.ApiResponse;
import com.example.meetingroom.common.AuthException;
import com.example.meetingroom.dto.AdminRoomDTO;
import com.example.meetingroom.entity.Equipment;
import com.example.meetingroom.entity.MeetingRoom;
import com.example.meetingroom.mapper.EquipmentMapper;
import com.example.meetingroom.mapper.MeetingRoomMapper;
import com.example.meetingroom.util.EquipmentNameUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@Validated
public class AdminController {

    private final MeetingRoomMapper meetingRoomMapper;
    private final EquipmentMapper equipmentMapper;

    @GetMapping("/rooms")
    public ApiResponse<Map<String, Object>> listRooms(HttpServletRequest request,
                                                      @RequestParam(defaultValue = "1") @Min(1) Long current,
                                                      @RequestParam(defaultValue = "10") @Min(1) Long size,
                                                      @RequestParam(required = false) String keyword,
                                                      @RequestParam(required = false) String status) {
        ensureAdmin(request);
        LambdaQueryWrapper<MeetingRoom> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(keyword != null && !keyword.isBlank(), MeetingRoom::getName, keyword)
                .or(keyword != null && !keyword.isBlank())
                .like(keyword != null && !keyword.isBlank(), MeetingRoom::getLocation, keyword)
                .eq(status != null && !status.isBlank(), MeetingRoom::getStatus, status)
                .orderByAsc(MeetingRoom::getId);
        Page<MeetingRoom> page = meetingRoomMapper.selectPage(new Page<>(current, size), wrapper);
        return ApiResponse.success(Map.of(
                "records", toAdminRoomDTOList(page.getRecords()),
                "total", page.getTotal(),
                "current", page.getCurrent(),
                "size", page.getSize()
        ));
    }

    @PostMapping("/rooms")
    @Transactional(rollbackFor = Exception.class)
    public ApiResponse<Boolean> createRoom(HttpServletRequest request, @RequestBody @Valid AdminRoomDTO roomDto) {
        ensureAdmin(request);
        MeetingRoom room = toMeetingRoom(roomDto);
        boolean created = meetingRoomMapper.insert(room) > 0;
        if (!created) {
            return ApiResponse.success(false);
        }
        syncRoomEquipments(room.getId(), roomDto.getEquipmentNames());
        return ApiResponse.success(true);
    }

    @PutMapping("/rooms/{id}")
    @Transactional(rollbackFor = Exception.class)
    public ApiResponse<Boolean> updateRoom(HttpServletRequest request,
                                           @PathVariable @Min(1) Long id,
                                           @RequestBody @Valid AdminRoomDTO roomDto) {
        ensureAdmin(request);
        MeetingRoom room = toMeetingRoom(roomDto);
        room.setId(id);
        boolean updated = meetingRoomMapper.updateById(room) > 0;
        if (!updated) {
            return ApiResponse.success(false);
        }
        syncRoomEquipments(id, roomDto.getEquipmentNames());
        return ApiResponse.success(true);
    }

    @DeleteMapping("/rooms/{id}")
    public ApiResponse<Boolean> deleteRoom(HttpServletRequest request, @PathVariable @Min(1) Long id) {
        ensureAdmin(request);
        return ApiResponse.success(meetingRoomMapper.deleteById(id) > 0);
    }

    @GetMapping("/equipments")
    public ApiResponse<Map<String, Object>> listEquipments(HttpServletRequest request,
                                                           @RequestParam(defaultValue = "1") @Min(1) Long current,
                                                           @RequestParam(defaultValue = "10") @Min(1) Long size,
                                                           @RequestParam(required = false) Long roomId,
                                                           @RequestParam(required = false) String keyword) {
        ensureAdmin(request);
        LambdaQueryWrapper<Equipment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(roomId != null, Equipment::getRoomId, roomId)
                .like(keyword != null && !keyword.isBlank(), Equipment::getEquipmentName, keyword)
                .orderByAsc(Equipment::getRoomId)
                .orderByAsc(Equipment::getId);
        Page<Equipment> page = equipmentMapper.selectPage(new Page<>(current, size), wrapper);
        List<Equipment> equipments = page.getRecords();
        equipments.forEach(item -> item.setEquipmentName(EquipmentNameUtils.toDisplayName(item.getEquipmentName())));
        return ApiResponse.success(Map.of(
                "records", equipments,
                "total", page.getTotal(),
                "current", page.getCurrent(),
                "size", page.getSize()
        ));
    }

    @PostMapping("/equipments")
    public ApiResponse<Boolean> createEquipment(HttpServletRequest request, @RequestBody @Valid Equipment equipment) {
        ensureAdmin(request);
        equipment.setEquipmentName(EquipmentNameUtils.toDisplayName(equipment.getEquipmentName()));
        return ApiResponse.success(equipmentMapper.insert(equipment) > 0);
    }

    @PutMapping("/equipments/{id}")
    public ApiResponse<Boolean> updateEquipment(HttpServletRequest request,
                                                @PathVariable @Min(1) Long id,
                                                @RequestBody @Valid Equipment equipment) {
        ensureAdmin(request);
        equipment.setId(id);
        equipment.setEquipmentName(EquipmentNameUtils.toDisplayName(equipment.getEquipmentName()));
        return ApiResponse.success(equipmentMapper.updateById(equipment) > 0);
    }

    @DeleteMapping("/equipments/{id}")
    public ApiResponse<Boolean> deleteEquipment(HttpServletRequest request, @PathVariable @Min(1) Long id) {
        ensureAdmin(request);
        return ApiResponse.success(equipmentMapper.deleteById(id) > 0);
    }

    private void ensureAdmin(HttpServletRequest request) {
        Object roleAttr = request.getAttribute("currentUserRole");
        String role = roleAttr == null ? null : roleAttr.toString();
        if (!"ADMIN".equalsIgnoreCase(role)) {
            throw new AuthException(403, "无权限访问管理功能");
        }
    }

    private MeetingRoom toMeetingRoom(AdminRoomDTO roomDto) {
        MeetingRoom room = new MeetingRoom();
        room.setName(roomDto.getName());
        room.setCapacity(roomDto.getCapacity());
        room.setLocation(roomDto.getLocation());
        room.setStatus(roomDto.getStatus());
        return room;
    }

    private List<AdminRoomDTO> toAdminRoomDTOList(List<MeetingRoom> rooms) {
        if (rooms == null || rooms.isEmpty()) {
            return List.of();
        }

        List<Long> roomIds = rooms.stream()
                .map(MeetingRoom::getId)
                .filter(Objects::nonNull)
                .toList();

        Map<Long, List<String>> equipmentMap = loadEquipmentMap(roomIds);
        List<AdminRoomDTO> result = new ArrayList<>();
        for (MeetingRoom room : rooms) {
            AdminRoomDTO dto = new AdminRoomDTO();
            dto.setId(room.getId());
            dto.setName(room.getName());
            dto.setCapacity(room.getCapacity());
            dto.setLocation(room.getLocation());
            dto.setStatus(room.getStatus());
            dto.setEquipmentNames(equipmentMap.getOrDefault(room.getId(), List.of()));
            result.add(dto);
        }
        return result;
    }

    private Map<Long, List<String>> loadEquipmentMap(List<Long> roomIds) {
        if (roomIds == null || roomIds.isEmpty()) {
            return Map.of();
        }

        LambdaQueryWrapper<Equipment> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(Equipment::getRoomId, roomIds).orderByAsc(Equipment::getId);

        return equipmentMapper.selectList(wrapper).stream()
                .filter(item -> item.getEquipmentName() != null && !item.getEquipmentName().isBlank())
                .collect(Collectors.groupingBy(
                        Equipment::getRoomId,
                        Collectors.mapping(item -> EquipmentNameUtils.toDisplayName(item.getEquipmentName()), Collectors.toList())
                ));
    }

    private void syncRoomEquipments(Long roomId, List<String> equipmentNames) {
        LambdaQueryWrapper<Equipment> deleteWrapper = new LambdaQueryWrapper<>();
        deleteWrapper.eq(Equipment::getRoomId, roomId);
        equipmentMapper.delete(deleteWrapper);

        if (equipmentNames == null || equipmentNames.isEmpty()) {
            return;
        }

        List<String> normalizedNames = equipmentNames.stream()
                .filter(Objects::nonNull)
                .map(EquipmentNameUtils::toDisplayName)
                .filter(name -> !name.isBlank())
                .distinct()
                .toList();

        for (String equipmentName : normalizedNames) {
            Equipment equipment = new Equipment();
            equipment.setRoomId(roomId);
            equipment.setEquipmentName(equipmentName);
            equipmentMapper.insert(equipment);
        }
    }
}
