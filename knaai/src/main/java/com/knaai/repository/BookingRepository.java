package com.knaai.repository;

import com.knaai.entity.Booking;
import com.knaai.entity.BookingStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingRepository extends JpaRepository<Booking, UUID> {
    List<Booking> findByUserId(UUID userId);
    List<Booking> findBySalonId(UUID salonId);
    boolean existsBySlotIdAndStatus(UUID slotId, BookingStatus status);
    List<Booking> findByUserIdAndStatus(UUID userId, BookingStatus status);
}
