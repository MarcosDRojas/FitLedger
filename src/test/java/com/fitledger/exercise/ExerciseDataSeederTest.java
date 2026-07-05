package com.fitledger.exercise;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class ExerciseDataSeederTest {

    @Autowired
    private ExerciseRepository exerciseRepository;

    @Test
    void seedsAllExerciseJsonFiles() throws IOException {
        long jsonFileCount;
        try (Stream<Path> files = Files.list(Path.of("exercises"))) {
            jsonFileCount = files.filter(p -> p.toString().endsWith(".json")).count();
        }

        assertThat(exerciseRepository.count()).isEqualTo(jsonFileCount);
    }

    @Test
    void seedsKnownExerciseWithCorrectFields() {
        Optional<Exercise> airBike = exerciseRepository.findById("Air_Bike");

        assertThat(airBike).isPresent();
        Exercise exercise = airBike.get();
        assertThat(exercise.getName()).isEqualTo("Air Bike");
        assertThat(exercise.getForce()).isEqualTo("pull");
        assertThat(exercise.getLevel()).isEqualTo("beginner");
        assertThat(exercise.getCategory()).isEqualTo("strength");
        assertThat(exercise.getPrimaryMuscles()).containsExactly("abdominals");
        assertThat(exercise.getImages()).containsExactly("Air_Bike/0.jpg", "Air_Bike/1.jpg");
    }
}
