package com.fitledger.exercise;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * Loads every exercises/&#42;.json file into the exercise table on startup.
 * Upserts by id so re-running the app (or restarting) never duplicates rows.
 */
@Component
public class ExerciseDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ExerciseDataSeeder.class);

    private final ExerciseRepository exerciseRepository;
    private final ObjectMapper objectMapper;
    private final Path exerciseDataPath;

    public ExerciseDataSeeder(
            ExerciseRepository exerciseRepository,
            ObjectMapper objectMapper,
            @Value("${fitledger.exercise-data.path}") String exerciseDataPath) {
        this.exerciseRepository = exerciseRepository;
        this.objectMapper = objectMapper;
        this.exerciseDataPath = Path.of(exerciseDataPath);
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        if (!Files.isDirectory(exerciseDataPath)) {
            log.warn("Exercise data path {} does not exist, skipping seed", exerciseDataPath.toAbsolutePath());
            return;
        }

        int loaded = 0;
        try (Stream<Path> files = Files.list(exerciseDataPath)) {
            List<Path> jsonFiles = files.filter(p -> p.toString().endsWith(".json")).toList();
            for (Path file : jsonFiles) {
                ExerciseJson json = objectMapper.readValue(file.toFile(), ExerciseJson.class);
                upsert(json);
                loaded++;
            }
        }
        log.info("Seeded {} exercises from {}", loaded, exerciseDataPath.toAbsolutePath());
    }

    private void upsert(ExerciseJson json) {
        Exercise exercise = exerciseRepository.findById(json.id()).orElseGet(() -> new Exercise(json.id()));
        exercise.setName(json.name());
        exercise.setForce(json.force());
        exercise.setLevel(json.level());
        exercise.setMechanic(json.mechanic());
        exercise.setEquipment(json.equipment());
        exercise.setCategory(json.category());
        exercise.setPrimaryMuscles(json.primaryMuscles() == null ? List.of() : json.primaryMuscles());
        exercise.setSecondaryMuscles(json.secondaryMuscles() == null ? List.of() : json.secondaryMuscles());
        exercise.setInstructions(json.instructions() == null ? List.of() : json.instructions());
        exercise.setImages(json.images() == null ? List.of() : json.images());
        exerciseRepository.save(exercise);
    }
}
