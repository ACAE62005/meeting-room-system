package com.example.meetingroom.service;

import com.example.meetingroom.common.AuthException;
import com.example.meetingroom.dto.LoginRequestDTO;
import com.example.meetingroom.dto.RegisterRequestDTO;
import com.example.meetingroom.entity.User;
import com.example.meetingroom.mapper.UserMapper;
import com.example.meetingroom.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public Map<String, Object> login(LoginRequestDTO request) {
        User user = userMapper.findByUsername(request.getUsername());
        if (user == null) {
            throw new AuthException(401, "invalid username or password");
        }

        boolean matched = false;
        if (user.getPassword() != null && user.getPassword().startsWith("$2")) {
            matched = passwordEncoder.matches(request.getPassword(), user.getPassword());
        } else if (user.getPassword() != null && user.getPassword().equals(request.getPassword())) {
            matched = true;
            user.setPassword(passwordEncoder.encode(request.getPassword()));
            userMapper.updateById(user);
        }

        if (!matched) {
            throw new AuthException(401, "invalid username or password");
        }

        String token = jwtUtil.generateToken(user);
        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("tokenType", "Bearer");
        data.put("expiresIn", jwtUtil.getExpirationSeconds());
        data.put("user", buildUserData(user));
        return data;
    }

    public Map<String, Object> register(RegisterRequestDTO request) {
        User existingUser = userMapper.findByUsername(request.getUsername());
        if (existingUser != null) {
            throw new AuthException(400, "username already exists");
        }

        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole("USER");
        user.setCreateTime(LocalDateTime.now());
        int rows = userMapper.insert(user);
        if (rows <= 0) {
            throw new AuthException(500, "register failed");
        }

        Map<String, Object> data = new HashMap<>();
        data.put("id", user.getId());
        data.put("username", user.getUsername());
        data.put("role", user.getRole());
        return data;
    }

    private Map<String, Object> buildUserData(User user) {
        Map<String, Object> userData = new HashMap<>();
        userData.put("id", user.getId());
        userData.put("username", user.getUsername());
        userData.put("role", user.getRole());
        return userData;
    }
}
