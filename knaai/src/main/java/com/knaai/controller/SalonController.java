package com.knaai.controller;

import com.knaai.dto.SalonRequest;
import com.knaai.dto.ServiceRequest;
import com.knaai.dto.AvailabilityRequest;
import com.knaai.dto.ChairAvailability;
import com.knaai.dto.ChairCountRequest;
import com.knaai.entity.Salon;
import com.knaai.entity.Service;
import com.knaai.service.SalonService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import java.time.LocalDate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/salons")
public class SalonController {
    private final SalonService salons;

    public SalonController(SalonService salons) {
        this.salons = salons;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Salon create(@Valid @RequestBody SalonRequest request) {
        return salons.create(request);
    }

    @GetMapping("/{id}")
    public Salon get(@PathVariable UUID id) {
        return salons.get(id);
    }

    @GetMapping
    public List<Salon> near(
        @RequestParam double latitude,
        @RequestParam double longitude,
        @RequestParam(defaultValue = "10") double rangeKm) {
        return salons.near(latitude, longitude, rangeKm);
    }

    @PostMapping("/{id}/services")
    @ResponseStatus(HttpStatus.CREATED)
    public Service addService(@PathVariable UUID id, @Valid @RequestBody ServiceRequest request,
                              @AuthenticationPrincipal UUID accountId) {
        requireSalonOwner(id, accountId);
        return salons.addService(id, request);
    }

    @PutMapping("/{id}/services/{serviceId}")
    public Service updateService(@PathVariable UUID id, @PathVariable UUID serviceId,
                                 @Valid @RequestBody ServiceRequest request,
                                 @AuthenticationPrincipal UUID accountId) {
        requireSalonOwner(id, accountId);
        return salons.updateService(id, serviceId, request);
    }

    @GetMapping("/{id}/services")
    public List<Service> services(@PathVariable UUID id) {
        return salons.services(id);
    }

    @PutMapping("/{id}/chairs")
    public Salon updateChairCount(@PathVariable UUID id, @Valid @RequestBody ChairCountRequest request,
                                  @AuthenticationPrincipal UUID accountId) {
        requireSalonOwner(id, accountId);
        return salons.updateChairCount(id, request.chairs());
    }

    @GetMapping("/{id}/availability")
    public List<ChairAvailability> availability(@PathVariable UUID id, @RequestParam LocalDate date) {
        return salons.chairAvailability(id, date);
    }

    @PutMapping("/{id}/availability")
    public List<ChairAvailability> updateAvailability(@PathVariable UUID id,
                                                       @Valid @RequestBody AvailabilityRequest request,
                                                       @AuthenticationPrincipal UUID accountId) {
        requireSalonOwner(id, accountId);
        return salons.updateAvailability(id, request);
    }

    private void requireSalonOwner(UUID salonId, UUID accountId) {
        if (!salonId.equals(accountId)) {
            throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.FORBIDDEN, "Salon account does not match");
        }
    }
}
