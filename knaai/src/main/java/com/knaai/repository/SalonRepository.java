package com.knaai.repository;

import com.knaai.entity.Salon;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SalonRepository extends JpaRepository<Salon, UUID> {
    Optional<Salon> findByEmailId(String emailId);
}
