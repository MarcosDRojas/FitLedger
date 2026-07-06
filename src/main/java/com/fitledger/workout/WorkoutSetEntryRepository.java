package com.fitledger.workout;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface WorkoutSetEntryRepository extends JpaRepository<WorkoutSetEntry, Long> {

    List<WorkoutSetEntry> findByWorkoutSessionIdOrderBySetNumberAsc(Long workoutSessionId);

    @Query("""
            select w from WorkoutSetEntry w
            join fetch w.workoutSession s
            where s.user.id = :userId and w.exercise.id = :exerciseId
            order by s.performedAt asc
            """)
    List<WorkoutSetEntry> findHistoryByUserAndExercise(@Param("userId") Long userId, @Param("exerciseId") String exerciseId);
}
