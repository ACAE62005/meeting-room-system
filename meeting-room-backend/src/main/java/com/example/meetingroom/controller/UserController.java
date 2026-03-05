package com.example.meetingroom.controller;

import com.example.meetingroom.common.ApiResponse;
import com.example.meetingroom.dto.UserLoginDTO;
import com.example.meetingroom.dto.UserRegisterDTO;
import com.example.meetingroom.entity.User;
import com.example.meetingroom.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@RequestBody @Valid UserLoginDTO command) {
        User user = userService.login(command);
        if (user == null) {
            return ApiResponse.fail(401, "invalid username or password");
        }

        Map<String, Object> data = new HashMap<>();
        data.put("id", user.getId());
        data.put("username", user.getUsername());
        data.put("role", user.getRole());
        return ApiResponse.success(data);
    }

    @PostMapping("/register")
    public ApiResponse<Boolean> register(@RequestBody @Valid UserRegisterDTO command) {
        boolean success = userService.register(command);
        if (!success) {
            return ApiResponse.fail(400, "username already exists");
        }
        return ApiResponse.success(true);
    }
}
