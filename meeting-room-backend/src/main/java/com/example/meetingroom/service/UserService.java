package com.example.meetingroom.service;

import com.example.meetingroom.dto.UserLoginDTO;
import com.example.meetingroom.dto.UserRegisterDTO;
import com.example.meetingroom.entity.User;

public interface UserService {

    User login(UserLoginDTO command);

    boolean register(UserRegisterDTO command);
}
