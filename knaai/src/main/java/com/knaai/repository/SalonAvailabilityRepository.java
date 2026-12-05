package com.knaai.repository;

import com.knaai.entity.SalonAvailability;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;

public interface SalonAvailabilityRepository extends JpaRepository<SalonAvailability, UUID> {
    List<SalonAvailability> findBySalonIdAndDateOrderByChairNumber(UUID salonId, LocalDate date);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from SalonAvailability a where a.salon.id = :salonId and a.date = :date and a.chairNumber = :chairNumber")
    Optional<SalonAvailability> lockChairAvailability(@Param("salonId") UUID salonId,
                                                       @Param("date") LocalDate date,
                                                       @Param("chairNumber") int chairNumber);
    void deleteBySalonIdAndDate(UUID salonId, LocalDate date);
    void deleteBySalonIdAndChairNumberGreaterThan(UUID salonId, int chairNumber);
}
