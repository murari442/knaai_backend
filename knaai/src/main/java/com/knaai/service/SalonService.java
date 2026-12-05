package com.knaai.service;

import com.knaai.dto.SalonRequest;
import com.knaai.dto.ServiceRequest;
import com.knaai.entity.Salon;
import com.knaai.entity.Slot;
import com.knaai.entity.BookingStatus;
import com.knaai.exception.ConflictException;
import com.knaai.exception.ResourceNotFoundException;
import com.knaai.repository.SalonRepository;
import com.knaai.repository.ServiceRepository;
import com.knaai.repository.SlotRepository;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.util.stream.Collectors;
import com.knaai.repository.BookingRepository;
import com.knaai.dto.AvailabilityRequest;
import com.knaai.dto.ChairAvailability;
import com.knaai.entity.SalonAvailability;
import com.knaai.repository.SalonAvailabilityRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

@org.springframework.stereotype.Service
public class SalonService {
    private final SalonRepository salons;
    private final ServiceRepository services;
    private final SlotRepository slots;
    private final BookingRepository bookings;
    private final PasswordEncoder passwordEncoder;
    private final SalonAvailabilityRepository availability;

    public SalonService(SalonRepository salons, ServiceRepository services, SlotRepository slots,
                        BookingRepository bookings, PasswordEncoder passwordEncoder,
                        SalonAvailabilityRepository availability) {
        this.salons = salons;
        this.services = services;
        this.slots = slots;
        this.bookings = bookings;
        this.passwordEncoder = passwordEncoder;
        this.availability = availability;
    }

    public Salon create(SalonRequest request) {
        Salon salon = new Salon();
        salon.setName(request.name());
        salon.setPhoneNumber(request.phoneNumber());
        salon.setEmailId(request.emailId());
        salon.setAddress(request.address());
        salon.setLatitude(request.latitude());
        salon.setLongitude(request.longitude());
        salon.setChairs(request.chairs());
        salon.setPassword(passwordEncoder.encode(request.password()));
        return salons.save(salon);
    }

    @Transactional
    public Salon updateChairCount(UUID salonId, int chairCount) {
        if (chairCount < 1) {
            throw new IllegalArgumentException("A salon must have at least one chair");
        }
        Salon salon = salons.findById(salonId)
            .orElseThrow(() -> new ResourceNotFoundException("Salon not found: " + salonId));
        if (chairCount < salon.getChairs()) {
            boolean chairInUse = bookings.findBySalonId(salonId).stream()
                .filter(booking -> booking.getStatus() == BookingStatus.ACTIVE)
                .anyMatch(booking -> booking.getSlot().getChairNumber() > chairCount);
            if (chairInUse) {
                throw new ConflictException("Cannot remove a chair with an active booking");
            }
            availability.deleteBySalonIdAndChairNumberGreaterThan(salonId, chairCount);
        }
        salon.setChairs(chairCount);
        return salons.save(salon);
    }

    @Transactional(readOnly = true)
    public Salon get(UUID id) {
        return salons.findById(id).orElseThrow(() -> new ResourceNotFoundException("Salon not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<Salon> near(double latitude, double longitude, double rangeKm) {
        return salons.findAll().stream().filter(salon -> distanceKm(
            latitude, longitude,
            salon.getLatitude().doubleValue(), salon.getLongitude().doubleValue()) <= rangeKm).toList();
    }

    @Transactional
    public com.knaai.entity.Service addService(UUID salonId, ServiceRequest request) {
        Salon salon = get(salonId);
        com.knaai.entity.Service service = new com.knaai.entity.Service();
        service.setName(request.name());
        service.setPrice(request.price());
        service.setDurationMinutes(request.durationMinutes());
        service.setSalon(salon);
        return services.save(service);
    }

    @Transactional(readOnly = true)
    public List<com.knaai.entity.Service> services(UUID salonId) {
        get(salonId);
        return services.findBySalonId(salonId);
    }

    @Transactional
    public com.knaai.entity.Service updateService(UUID salonId, UUID serviceId, ServiceRequest request) {
        get(salonId);
        com.knaai.entity.Service service = services.findById(serviceId)
            .orElseThrow(() -> new ResourceNotFoundException("Service not found: " + serviceId));
        if (!service.getSalon().getId().equals(salonId)) {
            throw new ConflictException("Service does not belong to this salon");
        }
        service.setName(request.name());
        service.setPrice(request.price());
        service.setDurationMinutes(request.durationMinutes());
        return services.save(service);
    }

    @Transactional
    public Slot addSlot(UUID salonId, UUID serviceId, OffsetDateTime start, OffsetDateTime end) {
        Salon salon = get(salonId);
        com.knaai.entity.Service service = services.findById(serviceId)
            .orElseThrow(() -> new ResourceNotFoundException("Service not found: " + serviceId));
        if (!service.getSalon().getId().equals(salonId)) {
            throw new ConflictException("Service does not belong to this salon");
        }
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("Slot endTime must be after startTime");
        }
        Slot slot = new Slot();
        slot.setSalon(salon);
        slot.setServices(List.of(service));
        slot.setChairNumber(1);
        slot.setDurationMinutes(service.getDurationMinutes());
        slot.setTotalPrice(service.getPrice());
        slot.setStartTime(start);
        slot.setEndTime(end);
        return slots.save(slot);
    }

    @Transactional(readOnly = true)
    public List<Slot> slots(UUID salonId) {
        Salon salon = get(salonId);
        return List.copyOf(salon.getSlots());
    }

    @Transactional
    public List<ChairAvailability> updateAvailability(UUID salonId, AvailabilityRequest request) {
        Salon salon = get(salonId);
        if (request.chairs().isEmpty()) {
            throw new IllegalArgumentException("At least one chair must be configured");
        }
        var salonOffset = request.chairs().get(0).workingHourStart().getOffset();
        if (!request.date().equals(LocalDate.now(salonOffset))) {
            throw new ConflictException("Availability can only be updated for today");
        }
        Set<Integer> chairNumbers = request.chairs().stream()
            .map(com.knaai.dto.ChairHoursRequest::chairNumber).collect(Collectors.toSet());
        if (chairNumbers.size() != request.chairs().size()
            || request.chairs().stream().anyMatch(chair -> chair.chairNumber() > salon.getChairs())) {
            throw new IllegalArgumentException("Each chair number must be unique and within the salon chair count");
        }
        for (var chair : request.chairs()) {
            if (!chair.workingHourStart().isBefore(chair.workingHourEnd())
                || !chair.workingHourStart().toLocalDate().equals(request.date())
                || !chair.workingHourEnd().toLocalDate().equals(request.date())
                || !chair.workingHourStart().getOffset().equals(salonOffset)
                || !chair.workingHourEnd().getOffset().equals(salonOffset)) {
                throw new IllegalArgumentException("Chair working hours must be valid times on the selected day");
            }
            boolean hasConflictingBooking = bookings.findBySalonId(salonId).stream()
                .filter(booking -> booking.getStatus() == BookingStatus.ACTIVE)
                .filter(booking -> booking.getSlot().getChairNumber() == chair.chairNumber())
                .anyMatch(booking -> booking.getSlot().getStartTime().isBefore(chair.workingHourStart())
                    || booking.getSlot().getEndTime().isAfter(chair.workingHourEnd()));
            if (hasConflictingBooking) {
                throw new ConflictException("Working hours cannot exclude an active booking");
            }
        }
        boolean omittedBookedChair = bookings.findBySalonId(salonId).stream()
            .filter(booking -> booking.getStatus() == BookingStatus.ACTIVE)
            .filter(booking -> booking.getSlot().getStartTime().toLocalDate().equals(request.date()))
            .anyMatch(booking -> !chairNumbers.contains(booking.getSlot().getChairNumber()));
        if (omittedBookedChair) {
            throw new ConflictException("A chair with an active booking cannot be removed from today's availability");
        }
        List<SalonAvailability> existingAvailability =
            availability.findBySalonIdAndDateOrderByChairNumber(salonId, request.date());
        Map<Integer, SalonAvailability> availabilityByChair = existingAvailability.stream()
            .collect(Collectors.toMap(SalonAvailability::getChairNumber, row -> row));
        availability.deleteAll(existingAvailability.stream()
            .filter(row -> !chairNumbers.contains(row.getChairNumber()))
            .toList());
        for (var hours : request.chairs()) {
            SalonAvailability row = availabilityByChair.get(hours.chairNumber());
            if (row == null) {
                row = new SalonAvailability();
                row.setSalon(salon);
                row.setDate(request.date());
            }
            row.setChairNumber(hours.chairNumber());
            row.setWorkingHourStart(hours.workingHourStart());
            row.setWorkingHourEnd(hours.workingHourEnd());
            availability.save(row);
        }
        return chairAvailability(salonId, request.date());
    }

    @Transactional(readOnly = true)
    public List<ChairAvailability> chairAvailability(UUID salonId, LocalDate date) {
        get(salonId);
        return availability.findBySalonIdAndDateOrderByChairNumber(salonId, date).stream()
            .map(row -> new ChairAvailability(row.getChairNumber(), row.getWorkingHourStart(),
                row.getWorkingHourEnd(), bookings.findBySalonId(salonId).stream()
                    .filter(booking -> booking.getStatus() == BookingStatus.ACTIVE)
                    .filter(booking -> booking.getSlot().getChairNumber() == row.getChairNumber())
                    .filter(booking -> booking.getSlot().getStartTime().toLocalDate().equals(date))
                    .map(booking -> new ChairAvailability.BusyInterval(
                        booking.getSlot().getStartTime(), booking.getSlot().getEndTime()))
                    .toList()))
            .toList();
    }

    private double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double earthRadius = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
            + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
            * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return earthRadius * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
