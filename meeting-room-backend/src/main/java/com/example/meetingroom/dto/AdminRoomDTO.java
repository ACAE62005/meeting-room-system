package com.example.meetingroom.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class AdminRoomDTO {

    private Long id;

    @NotBlank(message = "会议室名称不能为空")
    private String name;

    @NotNull(message = "会议室容量不能为空")
    @Min(value = 1, message = "会议室容量必须大于 0")
    private Integer capacity;

    @NotBlank(message = "会议室位置不能为空")
    private String location;

    @NotBlank(message = "会议室状态不能为空")
    private String status;

    private List<String> equipmentNames;
}
