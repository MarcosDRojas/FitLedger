package com.fitledger.workout;

import com.fitledger.exercise.Exercise;
import com.fitledger.exercise.ExerciseRepository;
import com.fitledger.user.User;
import com.fitledger.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
public class WorkoutTemplateController {

    private final UserRepository userRepository;
    private final ExerciseRepository exerciseRepository;
    private final WorkoutTemplateRepository workoutTemplateRepository;
    private final WorkoutTemplateExerciseRepository workoutTemplateExerciseRepository;
    private final WorkoutSessionRepository workoutSessionRepository;
    private final WorkoutSetEntryRepository workoutSetEntryRepository;

    public WorkoutTemplateController(
            UserRepository userRepository,
            ExerciseRepository exerciseRepository,
            WorkoutTemplateRepository workoutTemplateRepository,
            WorkoutTemplateExerciseRepository workoutTemplateExerciseRepository,
            WorkoutSessionRepository workoutSessionRepository,
            WorkoutSetEntryRepository workoutSetEntryRepository) {
        this.userRepository = userRepository;
        this.exerciseRepository = exerciseRepository;
        this.workoutTemplateRepository = workoutTemplateRepository;
        this.workoutTemplateExerciseRepository = workoutTemplateExerciseRepository;
        this.workoutSessionRepository = workoutSessionRepository;
        this.workoutSetEntryRepository = workoutSetEntryRepository;
    }

    @PostMapping("/api/users/{userId}/templates")
    public ResponseEntity<WorkoutTemplateResponse> createTemplate(
            @PathVariable Long userId, @Valid @RequestBody CreateTemplateRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User " + userId + " not found"));
        WorkoutTemplate saved = workoutTemplateRepository.save(new WorkoutTemplate(user, request.name()));
        return ResponseEntity.status(HttpStatus.CREATED).body(WorkoutTemplateResponse.from(saved));
    }

    @GetMapping("/api/users/{userId}/templates")
    public List<WorkoutTemplateResponse> listTemplates(@PathVariable Long userId) {
        return workoutTemplateRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(WorkoutTemplateResponse::from)
                .toList();
    }

    @GetMapping("/api/templates/{id}")
    public WorkoutTemplateResponse getTemplate(@PathVariable Long id) {
        return WorkoutTemplateResponse.from(findTemplateOrThrow(id));
    }

    @PostMapping("/api/templates/{id}/exercises")
    public ResponseEntity<WorkoutTemplateExerciseResponse> addExercise(
            @PathVariable Long id, @Valid @RequestBody AddTemplateExerciseRequest request) {
        WorkoutTemplate template = findTemplateOrThrow(id);
        Exercise exercise = exerciseRepository.findById(request.exerciseId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Exercise " + request.exerciseId() + " not found"));

        WorkoutTemplateExercise entry = new WorkoutTemplateExercise(template, exercise, request.position(), request.targetSets());
        entry.setTargetReps(request.targetReps());
        entry.setTargetWeight(request.targetWeight());
        entry.setNotes(request.notes());

        WorkoutTemplateExercise saved = workoutTemplateExerciseRepository.save(entry);
        return ResponseEntity.status(HttpStatus.CREATED).body(WorkoutTemplateExerciseResponse.from(saved));
    }

    @GetMapping("/api/templates/{id}/exercises")
    public List<WorkoutTemplateExerciseResponse> listTemplateExercises(@PathVariable Long id) {
        findTemplateOrThrow(id);
        return workoutTemplateExerciseRepository.findByWorkoutTemplateIdOrderByPositionAsc(id).stream()
                .map(WorkoutTemplateExerciseResponse::from)
                .toList();
    }

    @DeleteMapping("/api/templates/{id}")
    public ResponseEntity<Void> deleteTemplate(@PathVariable Long id) {
        WorkoutTemplate template = findTemplateOrThrow(id);
        workoutTemplateExerciseRepository.deleteAll(
                workoutTemplateExerciseRepository.findByWorkoutTemplateIdOrderByPositionAsc(id));
        workoutTemplateRepository.delete(template);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/templates/{id}/start")
    public ResponseEntity<WorkoutSessionResponse> startTemplate(
            @PathVariable Long id, @Valid @RequestBody StartTemplateRequest request) {
        WorkoutTemplate template = findTemplateOrThrow(id);
        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User " + request.userId() + " not found"));

        WorkoutSession session = workoutSessionRepository.save(
                new WorkoutSession(user, "Started from template: " + template.getName()));

        List<WorkoutTemplateExercise> templateExercises =
                workoutTemplateExerciseRepository.findByWorkoutTemplateIdOrderByPositionAsc(id);
        for (WorkoutTemplateExercise templateExercise : templateExercises) {
            for (int setNumber = 1; setNumber <= templateExercise.getTargetSets(); setNumber++) {
                WorkoutSetEntry placeholder = new WorkoutSetEntry(session, templateExercise.getExercise(), setNumber);
                placeholder.setReps(templateExercise.getTargetReps());
                placeholder.setWeight(templateExercise.getTargetWeight());
                workoutSetEntryRepository.save(placeholder);
            }
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(WorkoutSessionResponse.from(session));
    }

    private WorkoutTemplate findTemplateOrThrow(Long id) {
        return workoutTemplateRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Template " + id + " not found"));
    }

    public record CreateTemplateRequest(@NotBlank String name) {
    }

    public record AddTemplateExerciseRequest(
            @NotNull String exerciseId,
            int position,
            int targetSets,
            Integer targetReps,
            Double targetWeight,
            String notes) {
    }

    public record StartTemplateRequest(@NotNull Long userId) {
    }
}
