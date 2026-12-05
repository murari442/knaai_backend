package com.knaai.repository;

import com.knaai.entity.Service;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceRepository extends JpaRepository<Service, UUID> {
    List<Service> findBySalonId(UUID salonId);
}
