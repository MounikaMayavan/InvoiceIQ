package com.invoiceiq.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class PageController {

    @GetMapping("/")
    public String index() { return "redirect:/login"; }

    @GetMapping("/login")
    public String login() { return "login"; }

    @GetMapping("/register")
    public String register() { return "register"; }

    @GetMapping("/forgot-password")
    public String forgotPassword() { return "forgot-password"; }

    @GetMapping("/reset-password")
    public String resetPassword(@RequestParam String token) { return "reset-password"; }

    @GetMapping("/dashboard")
    public String dashboard() { return "dashboard"; }

    @GetMapping("/upload")
    public String upload() { return "upload"; }

    @GetMapping("/invoices")
    public String invoices() { return "invoices"; }

    @GetMapping("/search")
    public String search() { return "search"; }

    @GetMapping("/profile")
    public String profile() { return "profile"; }

    @GetMapping("/admin")
    public String admin() { return "admin"; }
}
