package com.fitledger.workout;

import java.time.Instant;

public record WorkoutTemplateResponse(Long id, Long userId, String name, Instant createdAt) {

    public static WorkoutTemplateResponse from(WorkoutTemplate template) {
        return new WorkoutTemplateResponse(
                template.getId(),
                template.getUser().getId(),
                template.getName(),
                template.getCreatedAt());
    }
}
