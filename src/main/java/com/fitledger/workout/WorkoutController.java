package com.fitledger.workout;

import com.fitledger.exercise.Exercise;
import com.fitledger.exercise.ExerciseRepository;
import com.fitledger.user.User;
import com.fitledger.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
public class WorkoutController {

    private final UserRepository userRepository;
    private final ExerciseRepository exerciseRepository;
    private final WorkoutSessionRepository workoutSessionRepository;
    private final WorkoutSetEntryRepository workoutSetEntryRepository;

    public WorkoutController(
            UserRepository userRepository,
            ExerciseRepository exerciseRepository,
            WorkoutSessionRepository workoutSessionRepository,
            WorkoutSetEntryRepository workoutSetEntryRepository) {
        this.userRepository = userRepository;
        this.exerciseRepository = exerciseRepository;
        this.workoutSessionRepository = workoutSessionRepository;
        this.workoutSetEntryRepository = workoutSetEntryRepository;
    }

    @PostMapping("/api/users/{userId}/workouts")
    public ResponseEntity<WorkoutSessionResponse> createSession(
            @PathVariable Long userId, @RequestBody CreateSessionRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User " + userId + " not found"));
        WorkoutSession session = new WorkoutSession(user, request.notes());
        WorkoutSession saved = workoutSessionRepository.save(session);
        return ResponseEntity.status(HttpStatus.CREATED).body(WorkoutSessionResponse.from(saved));
    }

    @GetMapping("/api/users/{userId}/workouts")
    public List<WorkoutSessionResponse> listSessions(@PathVariable Long userId) {
        return workoutSessionRepository.findByUserIdOrderByPerformedAtDesc(userId).stream()
                .map(WorkoutSessionResponse::from)
                .toList();
    }

    @PostMapping("/api/workouts/{sessionId}/sets")
    public ResponseEntity<WorkoutSetEntryResponse> logSet(
            @PathVariable Long sessionId, @Valid @RequestBody LogSetRequest request) {
        WorkoutSession session = workoutSessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Session " + sessionId + " not found"));
        Exercise exercise = exerciseRepository.findById(request.exerciseId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Exercise " + request.exerciseId() + " not found"));

        WorkoutSetEntry entry = new WorkoutSetEntry(session, exercise, request.setNumber());
        entry.setReps(request.reps());
        entry.setWeight(request.weight());
        entry.setWeightUnit(request.weightUnit());
        entry.setDurationSeconds(request.durationSeconds());
        entry.setNotes(request.notes());

        WorkoutSetEntry saved = workoutSetEntryRepository.save(entry);
        return ResponseEntity.status(HttpStatus.CREATED).body(WorkoutSetEntryResponse.from(saved));
    }

    @GetMapping("/api/workouts/{sessionId}/sets")
    public List<WorkoutSetEntryResponse> listSets(@PathVariable Long sessionId) {
        return workoutSetEntryRepository.findByWorkoutSessionIdOrderBySetNumberAsc(sessionId).stream()
                .map(WorkoutSetEntryResponse::from)
                .toList();
    }

    public record CreateSessionRequest(String notes) {
    }

    public record LogSetRequest(
            @NotNull String exerciseId,
            int setNumber,
            Integer reps,
            Double weight,
            String weightUnit,
            Integer durationSeconds,
            String notes) {
    }
}
