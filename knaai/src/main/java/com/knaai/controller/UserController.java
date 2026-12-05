package com.knaai.controller;

import com.knaai.dto.UserRequest;
import com.knaai.entity.User;
import com.knaai.service.UserService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService users;

    public UserController(UserService users) {
        this.users = users;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public User create(@Valid @RequestBody UserRequest request) {
        return users.create(request);
    }

    @GetMapping("/{id}")
    public User get(@PathVariable UUID id, @AuthenticationPrincipal UUID accountId) {
        requireOwner(id, accountId);
        return users.get(id);
    }

    @GetMapping("/{id}/bookings")
    public java.util.List<com.knaai.entity.Booking> bookings(
        @PathVariable UUID id, @AuthenticationPrincipal UUID accountId) {
        requireOwner(id, accountId);
        return users.bookings(id);
    }

    private void requireOwner(UUID userId, UUID accountId) {
        if (!userId.equals(accountId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account does not match authenticated user");
        }
    }
}
