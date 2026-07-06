package com.fitledger.exercise;

import com.fitledger.user.User;
import com.fitledger.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
public class ExerciseController {

    private final ExerciseRepository exerciseRepository;
    private final UserRepository userRepository;
    private final UserFavoriteExerciseRepository userFavoriteExerciseRepository;

    public ExerciseController(
            ExerciseRepository exerciseRepository,
            UserRepository userRepository,
            UserFavoriteExerciseRepository userFavoriteExerciseRepository) {
        this.exerciseRepository = exerciseRepository;
        this.userRepository = userRepository;
        this.userFavoriteExerciseRepository = userFavoriteExerciseRepository;
    }

    @GetMapping("/api/exercises")
    public Page<Exercise> search(
            @RequestParam(required = false) String muscle,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String equipment,
            @RequestParam(required = false) String q,
            @PageableDefault(size = 20) Pageable pageable) {
        return exerciseRepository.search(muscle, category, equipment, q, pageable);
    }

    @GetMapping("/api/exercises/{id}")
    public Exercise getExercise(@PathVariable String id) {
        return exerciseRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Exercise " + id + " not found"));
    }

    @PostMapping("/api/exercises")
    public ResponseEntity<Exercise> createCustomExercise(@Valid @RequestBody CreateExerciseRequest request) {
        userRepository.findById(request.userId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User " + request.userId() + " not found"));

        String id = request.name().trim().replaceAll("\\s+", "_");
        if (exerciseRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Exercise " + id + " already exists");
        }

        Exercise exercise = new Exercise(id);
        exercise.setName(request.name());
        exercise.setForce(request.force());
        exercise.setLevel(request.level());
        exercise.setMechanic(request.mechanic());
        exercise.setEquipment(request.equipment());
        exercise.setCategory(request.category());
        exercise.setPrimaryMuscles(request.primaryMuscles());
        exercise.setSecondaryMuscles(request.secondaryMuscles());
        exercise.setInstructions(request.instructions());
        exercise.setCreatedByUserId(request.userId());

        Exercise saved = exerciseRepository.save(exercise);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PostMapping("/api/users/{userId}/favorites/{exerciseId}")
    public ResponseEntity<Void> addFavorite(@PathVariable Long userId, @PathVariable String exerciseId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User " + userId + " not found"));
        Exercise exercise = exerciseRepository.findById(exerciseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Exercise " + exerciseId + " not found"));

        if (userFavoriteExerciseRepository.findByUserIdAndExerciseId(userId, exerciseId).isEmpty()) {
            userFavoriteExerciseRepository.save(new UserFavoriteExercise(user, exercise));
        }
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @DeleteMapping("/api/users/{userId}/favorites/{exerciseId}")
    public ResponseEntity<Void> removeFavorite(@PathVariable Long userId, @PathVariable String exerciseId) {
        userFavoriteExerciseRepository.findByUserIdAndExerciseId(userId, exerciseId)
                .ifPresent(userFavoriteExerciseRepository::delete);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/users/{userId}/favorites")
    public List<Exercise> listFavorites(@PathVariable Long userId) {
        return userFavoriteExerciseRepository.findFavoriteExercisesByUserId(userId);
    }

    public record CreateExerciseRequest(
            @NotNull Long userId,
            @NotBlank String name,
            String force,
            @NotBlank String level,
            String mechanic,
            String equipment,
            @NotBlank String category,
            List<String> primaryMuscles,
            List<String> secondaryMuscles,
            List<String> instructions) {
    }
}
