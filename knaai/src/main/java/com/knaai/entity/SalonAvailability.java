package com.knaai.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "salon_availability", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"salon_id", "availability_date", "chair_number"})
})
public class SalonAvailability {
    @Id
    private UUID id = UUID.randomUUID();

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "salon_id", nullable = false)
    private Salon salon;

    @Column(name = "availability_date", nullable = false)
    private LocalDate date;

    @Column(name = "chair_number", nullable = false)
    private int chairNumber;

    @Column(nullable = false)
    private OffsetDateTime workingHourStart;

    @Column(nullable = false)
    private OffsetDateTime workingHourEnd;

    public UUID getId() { return id; }
    public Salon getSalon() { return salon; }
    public void setSalon(Salon salon) { this.salon = salon; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public int getChairNumber() { return chairNumber; }
    public void setChairNumber(int chairNumber) { this.chairNumber = chairNumber; }
    public OffsetDateTime getWorkingHourStart() { return workingHourStart; }
    public void setWorkingHourStart(OffsetDateTime workingHourStart) { this.workingHourStart = workingHourStart; }
    public OffsetDateTime getWorkingHourEnd() { return workingHourEnd; }
    public void setWorkingHourEnd(OffsetDateTime workingHourEnd) { this.workingHourEnd = workingHourEnd; }
}
