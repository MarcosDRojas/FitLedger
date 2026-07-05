package com.fitledger.workout;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WorkoutSetEntryRepository extends JpaRepository<WorkoutSetEntry, Long> {

    List<WorkoutSetEntry> findByWorkoutSessionIdOrderBySetNumberAsc(Long workoutSessionId);
}
