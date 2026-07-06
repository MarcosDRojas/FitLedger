package com.fitledger.workout;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WorkoutTemplateExerciseRepository extends JpaRepository<WorkoutTemplateExercise, Long> {

    List<WorkoutTemplateExercise> findByWorkoutTemplateIdOrderByPositionAsc(Long workoutTemplateId);
}
