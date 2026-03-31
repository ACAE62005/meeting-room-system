package com.example.meetingroom.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SpaForwardController {

    @GetMapping({
            "/",
            "/login",
            "/rooms",
            "/rooms/{id}",
            "/reservation",
            "/my-reservations",
            "/admin",
            "/admin/rooms",
            "/admin/equipments"
    })
    public String forwardToIndex() {
        return "forward:/index.html";
    }
}
