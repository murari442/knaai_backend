package com.knaai.controller;

import com.knaai.dto.AppointmentRequest;
import com.knaai.dto.SalonAppointmentRequest;
import com.knaai.entity.Booking;
import com.knaai.service.BookingService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private final BookingService bookings;

    public BookingController(BookingService bookings) {
        this.bookings = bookings;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Booking create(@Valid @RequestBody AppointmentRequest request,
                          @AuthenticationPrincipal UUID accountId) {
        return bookings.create(accountId, request);
    }

    @PutMapping("/{id}")
    public Booking update(@PathVariable UUID id, @Valid @RequestBody AppointmentRequest request,
                         @AuthenticationPrincipal UUID accountId) {
        return bookings.updateAppointmentByUser(id, request, accountId);
    }

    @PostMapping("/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable UUID id, @AuthenticationPrincipal UUID accountId) {
        bookings.cancelByUser(id, accountId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id, @AuthenticationPrincipal UUID accountId) {
        bookings.deleteByUser(id, accountId);
    }

    @GetMapping("/salons/{salonId}")
    public List<Booking> salonBookings(@PathVariable UUID salonId,
                                       @AuthenticationPrincipal UUID accountId) {
        requireAccount(salonId, accountId);
        return bookings.salonBookings(salonId);
    }

    @PostMapping("/salons/{salonId}")
    @ResponseStatus(HttpStatus.CREATED)
    public Booking createForSalon(@PathVariable UUID salonId,
                                  @Valid @RequestBody SalonAppointmentRequest request,
                                  @AuthenticationPrincipal UUID accountId) {
        requireAccount(salonId, accountId);
        return bookings.createWalkIn(salonId, request.appointment(), request.walkIn());
    }

    @PutMapping("/salons/{salonId}/{id}")
    public Booking updateSalonBooking(@PathVariable UUID salonId, @PathVariable UUID id,
                                      @Valid @RequestBody AppointmentRequest request,
                                      @AuthenticationPrincipal UUID accountId) {
        requireAccount(salonId, accountId);
        return bookings.updateAppointmentBySalon(id, request, salonId);
    }

    @PostMapping("/salons/{salonId}/{id}/complete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void completeSalonBooking(@PathVariable UUID salonId, @PathVariable UUID id,
                                     @AuthenticationPrincipal UUID accountId) {
        requireAccount(salonId, accountId);
        bookings.completeBySalon(id, salonId);
    }

    @DeleteMapping("/salons/{salonId}/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSalonBooking(@PathVariable UUID salonId, @PathVariable UUID id,
                                   @AuthenticationPrincipal UUID accountId) {
        requireAccount(salonId, accountId);
        bookings.deleteBySalon(id, salonId);
    }

    private void requireAccount(UUID accountId, UUID authenticatedId) {
        if (!accountId.equals(authenticatedId)) {
            throw new org.springframework.web.server.ResponseStatusException(
                HttpStatus.FORBIDDEN, "Account does not match authenticated user");
        }
    }
}
