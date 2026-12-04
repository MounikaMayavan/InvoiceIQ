package com.invoiceiq.service;

import com.invoiceiq.dto.LoginRequest;
import com.invoiceiq.dto.RegisterRequest;
import com.invoiceiq.entity.User;
import com.invoiceiq.exception.ResourceNotFoundException;
import com.invoiceiq.repository.UserRepository;
import com.invoiceiq.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authManager;
    private final JwtUtil jwtUtil;
    private final EmailService emailService;

    /** Registers a new user and returns a JWT token. */
    public String register(RegisterRequest req) {
        if (userRepository.existsByEmail(req.getEmail())) {
            throw new IllegalArgumentException("Email already registered");
        }
        User user = new User();
        user.setName(req.getName());
        user.setEmail(req.getEmail());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        userRepository.save(user);
        return jwtUtil.generateToken(user.getEmail());
    }

    /** Authenticates user credentials and returns a JWT token. */
    public String login(LoginRequest req) {
        authManager.authenticate(new UsernamePasswordAuthenticationToken(req.getEmail(), req.getPassword()));
        return jwtUtil.generateToken(req.getEmail());
    }

    /** Sends a password reset email with a token link. */
    public void forgotPassword(String email, String baseUrl) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("No account found for: " + email));
        String token = UUID.randomUUID().toString();
        user.setResetToken(token);
        userRepository.save(user);
        emailService.sendResetEmail(email, baseUrl + "/reset-password?token=" + token);
    }

    /** Resets the user's password using a valid reset token. */
    public void resetPassword(String token, String newPassword) {
        User user = userRepository.findByResetToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Invalid or expired reset token"));
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setResetToken(null);
        userRepository.save(user);
    }

    public User getByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    public User updateProfile(String email, String name) {
        User user = getByEmail(email);
        user.setName(name);
        return userRepository.save(user);
    }
}
