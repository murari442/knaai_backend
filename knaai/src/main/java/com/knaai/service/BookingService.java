package com.knaai.service;

import com.knaai.dto.AppointmentRequest;
import com.knaai.dto.WalkInBookingRequest;
import com.knaai.entity.Booking;
import com.knaai.entity.BookingStatus;
import com.knaai.entity.Salon;
import com.knaai.entity.SalonAvailability;
import com.knaai.entity.Service;
import com.knaai.entity.Slot;
import com.knaai.entity.User;
import com.knaai.exception.ConflictException;
import com.knaai.exception.ResourceNotFoundException;
import com.knaai.repository.BookingRepository;
import com.knaai.repository.SalonAvailabilityRepository;
import com.knaai.repository.SalonRepository;
import com.knaai.repository.ServiceRepository;
import com.knaai.repository.SlotRepository;
import com.knaai.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

@org.springframework.stereotype.Service
public class BookingService {
    private final BookingRepository bookings;
    private final UserRepository users;
    private final SalonRepository salons;
    private final SlotRepository slots;
    private final ServiceRepository services;
    private final SalonAvailabilityRepository availability;

    public BookingService(BookingRepository bookings, UserRepository users, SalonRepository salons,
                          SlotRepository slots, ServiceRepository services,
                          SalonAvailabilityRepository availability) {
        this.bookings = bookings;
        this.users = users;
        this.salons = salons;
        this.slots = slots;
        this.services = services;
        this.availability = availability;
    }

    @Transactional
    public Booking create(UUID userId, AppointmentRequest request) {
        User user = users.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        if (!bookings.findByUserIdAndStatus(userId, BookingStatus.ACTIVE).isEmpty()) {
            throw new ConflictException("User already has an active booking");
        }
        return createAppointment(request, user, null);
    }

    @Transactional
    public Booking createWalkIn(UUID salonId, AppointmentRequest request, WalkInBookingRequest walkIn) {
        if (!salonId.equals(request.salonId())) {
            throw new ConflictException("Booking salonId does not match");
        }
        return createAppointment(request, null, walkIn);
    }

    @Transactional(readOnly = true)
    public List<Booking> salonBookings(UUID salonId) {
        salons.findById(salonId).orElseThrow(() -> new ResourceNotFoundException("Salon not found: " + salonId));
        return bookings.findBySalonId(salonId);
    }

    @Transactional
    public Booking updateAppointmentByUser(UUID bookingId, AppointmentRequest request, UUID userId) {
        return updateAppointment(findOwnedBooking(bookingId, userId, true), request);
    }

    @Transactional
    public Booking updateAppointmentBySalon(UUID bookingId, AppointmentRequest request, UUID salonId) {
        return updateAppointment(findOwnedBooking(bookingId, salonId, false), request);
    }

    private Booking createAppointment(AppointmentRequest request, User user, WalkInBookingRequest walkIn) {
        Salon salon = salons.findById(request.salonId())
            .orElseThrow(() -> new ResourceNotFoundException("Salon not found: " + request.salonId()));
        Slot slot = createSlot(salon, request, null);
        Booking booking = new Booking();
        booking.setUser(user);
        booking.setSalon(salon);
        booking.setSlot(slot);
        if (walkIn != null) {
            booking.setCustomerName(walkIn.customerName().trim());
            booking.setCustomerPhone(walkIn.customerPhone() == null || walkIn.customerPhone().isBlank()
                ? null : walkIn.customerPhone().trim());
        }
        return bookings.save(booking);
    }

    private Booking updateAppointment(Booking booking, AppointmentRequest request) {
        if (booking.getStatus() != BookingStatus.ACTIVE) {
            throw new ConflictException("Only active bookings can be updated");
        }
        if (!booking.getSalon().getId().equals(request.salonId())) {
            throw new ConflictException("Booking cannot be moved to another salon");
        }
        Slot replacement = createSlot(booking.getSalon(), request, booking.getSlot().getId());
        booking.setSlot(replacement);
        return bookings.save(booking);
    }

    private Slot createSlot(Salon salon, AppointmentRequest request, UUID currentSlotId) {
        if (request.chairNumber() > salon.getChairs()) {
            throw new IllegalArgumentException("Chair number is outside this salon's chair count");
        }
        if (!request.startTime().toLocalDate().equals(LocalDate.now(request.startTime().getOffset()))) {
            throw new ConflictException("Bookings are only available for today");
        }
        if (!request.startTime().isAfter(OffsetDateTime.now(request.startTime().getOffset()))) {
            throw new ConflictException("Booking start time must be in the future");
        }
        if (new HashSet<>(request.serviceIds()).size() != request.serviceIds().size()) {
            throw new IllegalArgumentException("A service can only be selected once");
        }

        List<Service> selectedServices = request.serviceIds().stream()
            .map(id -> services.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Service not found: " + id)))
            .toList();
        if (selectedServices.stream().anyMatch(service -> !service.getSalon().getId().equals(salon.getId()))) {
            throw new ConflictException("Every selected service must belong to this salon");
        }
        long totalDuration = selectedServices.stream().mapToLong(Service::getDurationMinutes).sum();
        if (totalDuration > 1440) {
            throw new ConflictException("Selected services exceed the maximum appointment duration");
        }
        int duration = Math.toIntExact(totalDuration);
        BigDecimal price = selectedServices.stream().map(Service::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
        OffsetDateTime end = request.startTime().plusMinutes(duration);

        SalonAvailability chairAvailability = availability.lockChairAvailability(salon.getId(),
                request.startTime().toLocalDate(), request.chairNumber())
            .orElseThrow(() -> new ConflictException("This chair has no availability set for today"));
        if (request.startTime().isBefore(chairAvailability.getWorkingHourStart()) || end.isAfter(chairAvailability.getWorkingHourEnd())) {
            throw new ConflictException("Selected services do not fit within this chair's working hours");
        }

        boolean overlaps = bookings.findBySalonId(salon.getId()).stream()
            .filter(booking -> booking.getStatus() == BookingStatus.ACTIVE)
            .filter(booking -> currentSlotId == null || !booking.getSlot().getId().equals(currentSlotId))
            .map(Booking::getSlot)
            .filter(slot -> slot.getChairNumber() == request.chairNumber())
            .anyMatch(slot -> request.startTime().isBefore(slot.getEndTime()) && end.isAfter(slot.getStartTime()));
        if (overlaps) {
            throw new ConflictException("This chair is already booked for part of that time");
        }

        Slot slot = new Slot();
        slot.setSalon(salon);
        slot.setServices(selectedServices);
        slot.setChairNumber(request.chairNumber());
        slot.setDurationMinutes(duration);
        slot.setTotalPrice(price);
        slot.setStartTime(request.startTime());
        slot.setEndTime(end);
        return slots.save(slot);
    }

    @Transactional
    public void completeBySalon(UUID bookingId, UUID salonId) {
        Booking booking = findOwnedBooking(bookingId, salonId, false);
        booking.setStatus(BookingStatus.COMPLETED);
        bookings.save(booking);
    }

    @Transactional
    public void deleteBySalon(UUID bookingId, UUID salonId) {
        findOwnedBooking(bookingId, salonId, false);
        bookings.deleteById(bookingId);
    }

    @Transactional
    public void cancelByUser(UUID bookingId, UUID userId) {
        Booking booking = findOwnedBooking(bookingId, userId, true);
        booking.setStatus(BookingStatus.CANCELLED);
        bookings.save(booking);
    }

    @Transactional
    public void deleteByUser(UUID bookingId, UUID userId) {
        findOwnedBooking(bookingId, userId, true);
        bookings.deleteById(bookingId);
    }

    private Booking findOwnedBooking(UUID bookingId, UUID accountId, boolean userOwner) {
        Booking booking = bookings.findById(bookingId)
            .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + bookingId));
        UUID ownerId = userOwner ? booking.getUser() == null ? null : booking.getUser().getId()
            : booking.getSalon().getId();
        if (!accountId.equals(ownerId)) {
            throw new ConflictException("Booking does not belong to this account");
        }
        return booking;
    }

    @Transactional
    public void complete(UUID bookingId) {
        Booking booking = bookings.findById(bookingId)
            .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + bookingId));
        booking.setStatus(BookingStatus.COMPLETED);
        bookings.save(booking);
    }

    @Transactional
    public void cancel(UUID bookingId) {
        Booking booking = bookings.findById(bookingId)
            .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + bookingId));
        booking.setStatus(BookingStatus.CANCELLED);
        bookings.save(booking);
    }

    @Transactional
    public void delete(UUID bookingId) {
        if (!bookings.existsById(bookingId)) {
            throw new ResourceNotFoundException("Booking not found: " + bookingId);
        }
        bookings.deleteById(bookingId);
    }
}
