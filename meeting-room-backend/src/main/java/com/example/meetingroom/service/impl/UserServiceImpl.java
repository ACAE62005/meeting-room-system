package com.example.meetingroom.service.impl;

import com.example.meetingroom.dto.UserLoginDTO;
import com.example.meetingroom.dto.UserRegisterDTO;
import com.example.meetingroom.entity.User;
import com.example.meetingroom.mapper.UserMapper;
import com.example.meetingroom.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;

    @Override
    public User login(UserLoginDTO command) {
        User user = userMapper.findByUsername(command.getUsername());
        if (user == null) {
            return null;
        }
        return command.getPassword().equals(user.getPassword()) ? user : null;
    }

    @Override
    public boolean register(UserRegisterDTO command) {
        if (userMapper.findByUsername(command.getUsername()) != null) {
            return false;
        }

        User user = new User();
        user.setUsername(command.getUsername());
        user.setPassword(command.getPassword());
        user.setRole("USER");
        user.setCreateTime(LocalDateTime.now());
        return userMapper.insert(user) > 0;
    }
}
