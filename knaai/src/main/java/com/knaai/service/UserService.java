package com.knaai.service;

import com.knaai.dto.UserRequest;
import com.knaai.entity.Booking;
import com.knaai.entity.User;
import com.knaai.exception.ConflictException;
import com.knaai.exception.ResourceNotFoundException;
import com.knaai.repository.BookingRepository;
import com.knaai.repository.UserRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {
    private final UserRepository users;
    private final BookingRepository bookings;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, BookingRepository bookings, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.bookings = bookings;
        this.passwordEncoder = passwordEncoder;
    }

    public User create(UserRequest request) {
        users.findByEmailId(request.emailId()).ifPresent(user -> {
            throw new ConflictException("Email already exists: " + request.emailId());
        });
        User user = new User();
        user.setName(request.name());
        user.setPhoneNumber(request.phoneNumber());
        user.setEmailId(request.emailId());
        user.setPassword(passwordEncoder.encode(request.password()));
        return users.save(user);
    }

    public User get(UUID id) {
        return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
    }

    public List<User> list() {
        return users.findAll();
    }

    public List<Booking> bookings(UUID id) {
        get(id);
        return bookings.findByUserId(id);
    }
}
