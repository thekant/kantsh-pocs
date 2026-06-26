package com.poc.chatroom.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    /** After login, redirect based on role */
    @GetMapping("/home")
    public String home(Authentication auth) {
        if (auth.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN"))) {
            return "redirect:/admin/dashboard";
        }
        return "redirect:/user/chatroom";
    }

    @GetMapping("/admin/dashboard")
    public String adminDashboard() {
        return "admin";   // templates/admin.html
    }

    @GetMapping("/user/chatroom")
    public String userChatroom() {
        return "user";    // templates/user.html
    }
}
