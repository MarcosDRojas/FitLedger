package com.fitledger.workout;

import java.time.Instant;

public record WorkoutSessionResponse(Long id, Long userId, Instant performedAt, String notes) {

    public static WorkoutSessionResponse from(WorkoutSession session) {
        return new WorkoutSessionResponse(
                session.getId(), session.getUser().getId(), session.getPerformedAt(), session.getNotes());
    }
}
