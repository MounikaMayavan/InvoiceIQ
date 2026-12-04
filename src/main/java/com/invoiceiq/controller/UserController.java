package com.invoiceiq.controller;

import com.invoiceiq.entity.User;
import com.invoiceiq.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@Tag(name = "User Profile")
public class UserController {

    private final UserService userService;

    @GetMapping("/profile")
    @Operation(summary = "Get current user profile")
    public ResponseEntity<User> getProfile(@AuthenticationPrincipal UserDetails user) {
        return ResponseEntity.ok(userService.getByEmail(user.getUsername()));
    }

    @PutMapping("/profile")
    @Operation(summary = "Update user name")
    public ResponseEntity<User> updateProfile(@AuthenticationPrincipal UserDetails user,
                                              @RequestParam String name) {
        return ResponseEntity.ok(userService.updateProfile(user.getUsername(), name));
    }
}
