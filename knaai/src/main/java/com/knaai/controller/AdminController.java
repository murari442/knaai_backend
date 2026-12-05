package com.knaai.controller;

import com.knaai.entity.Booking;
import com.knaai.entity.Salon;
import com.knaai.entity.User;
import com.knaai.repository.BookingRepository;
import com.knaai.repository.SalonRepository;
import com.knaai.repository.UserRepository;
import com.knaai.service.BookingService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final UserRepository users;
    private final SalonRepository salons;
    private final BookingRepository bookings;
    private final BookingService bookingService;

    public AdminController(UserRepository users, SalonRepository salons, BookingRepository bookings,
                           BookingService bookingService) {
        this.users = users;
        this.salons = salons;
        this.bookings = bookings;
        this.bookingService = bookingService;
    }

    @GetMapping("/users")
    public List<User> users() {
        return users.findAll();
    }

    @GetMapping("/salons")
    public List<Salon> salons() {
        return salons.findAll();
    }

    @GetMapping("/bookings")
    public List<Booking> bookings() {
        return bookings.findAll();
    }

    @PostMapping("/bookings/{id}/complete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void completeBooking(@PathVariable UUID id) {
        bookingService.complete(id);
    }

    @PostMapping("/bookings/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelBooking(@PathVariable UUID id) {
        bookingService.cancel(id);
    }

    @DeleteMapping("/bookings/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBooking(@PathVariable UUID id) {
        bookingService.delete(id);
    }
}
