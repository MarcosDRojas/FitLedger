package com.fitledger.exercise;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ExerciseControllerTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void getExerciseByIdReturnsSeededData() {
        ResponseEntity<Exercise> response = restTemplate.getForEntity("/api/exercises/Air_Bike", Exercise.class);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getName()).isEqualTo("Air Bike");
    }

    @Test
    void searchByMuscleReturnsMatches() {
        ResponseEntity<JsonNode> response = restTemplate.getForEntity("/api/exercises?muscle=abdominals", JsonNode.class);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("content")).isNotEmpty();
    }
}
