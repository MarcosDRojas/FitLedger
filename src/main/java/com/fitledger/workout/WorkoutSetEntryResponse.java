package com.fitledger.workout;

public record WorkoutSetEntryResponse(
        Long id,
        Long workoutSessionId,
        String exerciseId,
        int setNumber,
        Integer reps,
        Double weight,
        String weightUnit,
        Integer durationSeconds,
        String notes) {

    public static WorkoutSetEntryResponse from(WorkoutSetEntry entry) {
        return new WorkoutSetEntryResponse(
                entry.getId(),
                entry.getWorkoutSession().getId(),
                entry.getExercise().getId(),
                entry.getSetNumber(),
                entry.getReps(),
                entry.getWeight(),
                entry.getWeightUnit(),
                entry.getDurationSeconds(),
                entry.getNotes());
    }
}
