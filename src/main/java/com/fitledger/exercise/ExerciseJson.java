package com.fitledger.exercise;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Mirrors the shape of free-exercise-db's schema.json, one file per exercise.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ExerciseJson(
        String id,
        String name,
        String force,
        String level,
        String mechanic,
        String equipment,
        String category,
        List<String> primaryMuscles,
        List<String> secondaryMuscles,
        List<String> instructions,
        List<String> images
) {
}
