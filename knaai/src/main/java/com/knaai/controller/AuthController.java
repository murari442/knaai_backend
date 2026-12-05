package com.knaai.controller;

import com.knaai.dto.AuthResponse;
import com.knaai.dto.LoginRequest;
import com.knaai.entity.Salon;
import com.knaai.entity.User;
import com.knaai.repository.SalonRepository;
import com.knaai.repository.UserRepository;
import com.knaai.security.JwtService;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserRepository users;
    private final SalonRepository salons;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final String adminEmail;
    private final String adminPassword;

    public AuthController(UserRepository users, SalonRepository salons,
                          PasswordEncoder passwordEncoder, JwtService jwtService,
                          @Value("${admin.email:}") String adminEmail,
                          @Value("${admin.password:}") String adminPassword) {
        this.users = users;
        this.salons = salons;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @PostMapping("/user/login")
    public AuthResponse loginUser(@Valid @RequestBody LoginRequest request) {
        User user = users.findByEmailId(request.emailId())
            .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new IllegalArgumentException("Invalid email or password");
        }
        return new AuthResponse(jwtService.generateToken(user.getId(), "USER"), "USER", user.getId());
    }

    @PostMapping("/salon/login")
    public AuthResponse loginSalon(@Valid @RequestBody LoginRequest request) {
        Salon salon = salons.findByEmailId(request.emailId())
            .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));
        if (!passwordEncoder.matches(request.password(), salon.getPassword())) {
            throw new IllegalArgumentException("Invalid email or password");
        }
        return new AuthResponse(jwtService.generateToken(salon.getId(), "SALON"), "SALON", salon.getId());
    }

    @PostMapping("/admin/login")
    public AuthResponse loginAdmin(@Valid @RequestBody LoginRequest request) {
        if (adminEmail.isBlank() || adminPassword.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Admin login is not configured");
        }
        boolean emailMatches = MessageDigest.isEqual(
            request.emailId().getBytes(StandardCharsets.UTF_8),
            adminEmail.getBytes(StandardCharsets.UTF_8));
        boolean passwordMatches = MessageDigest.isEqual(
            request.password().getBytes(StandardCharsets.UTF_8),
            adminPassword.getBytes(StandardCharsets.UTF_8));
        if (!emailMatches || !passwordMatches) {
            throw new IllegalArgumentException("Invalid email or password");
        }
        UUID accountId = UUID.nameUUIDFromBytes(("admin:" + adminEmail).getBytes(StandardCharsets.UTF_8));
        return new AuthResponse(jwtService.generateToken(accountId, "ADMIN"), "ADMIN", accountId);
    }
}
