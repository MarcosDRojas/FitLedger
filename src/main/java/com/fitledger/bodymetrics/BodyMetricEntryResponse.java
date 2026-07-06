package com.fitledger.bodymetrics;

import java.time.Instant;

public record BodyMetricEntryResponse(
        Long id,
        Long userId,
        Instant recordedAt,
        double weightKg,
        Double waistCm,
        Double chestCm,
        Double hipsCm,
        String notes) {

    public static BodyMetricEntryResponse from(BodyMetricEntry entry) {
        return new BodyMetricEntryResponse(
                entry.getId(),
                entry.getUser().getId(),
                entry.getRecordedAt(),
                entry.getWeightKg(),
                entry.getWaistCm(),
                entry.getChestCm(),
                entry.getHipsCm(),
                entry.getNotes());
    }
}
