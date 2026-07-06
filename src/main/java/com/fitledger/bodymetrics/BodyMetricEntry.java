package com.fitledger.bodymetrics;

import com.fitledger.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "body_metric_entries")
public class BodyMetricEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private Instant recordedAt = Instant.now();

    @Column(nullable = false)
    private double weightKg;

    private Double waistCm;

    private Double chestCm;

    private Double hipsCm;

    private String notes;

    protected BodyMetricEntry() {
        // required by JPA
    }

    public BodyMetricEntry(User user, double weightKg) {
        this.user = user;
        this.weightKg = weightKg;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }

    public double getWeightKg() {
        return weightKg;
    }

    public Double getWaistCm() {
        return waistCm;
    }

    public void setWaistCm(Double waistCm) {
        this.waistCm = waistCm;
    }

    public Double getChestCm() {
        return chestCm;
    }

    public void setChestCm(Double chestCm) {
        this.chestCm = chestCm;
    }

    public Double getHipsCm() {
        return hipsCm;
    }

    public void setHipsCm(Double hipsCm) {
        this.hipsCm = hipsCm;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
