package com.fitledger.workout;

public record WorkoutTemplateExerciseResponse(
        Long id,
        Long workoutTemplateId,
        String exerciseId,
        int position,
        int targetSets,
        Integer targetReps,
        Double targetWeight,
        String notes) {

    public static WorkoutTemplateExerciseResponse from(WorkoutTemplateExercise entry) {
        return new WorkoutTemplateExerciseResponse(
                entry.getId(),
                entry.getWorkoutTemplate().getId(),
                entry.getExercise().getId(),
                entry.getPosition(),
                entry.getTargetSets(),
                entry.getTargetReps(),
                entry.getTargetWeight(),
                entry.getNotes());
    }
}
