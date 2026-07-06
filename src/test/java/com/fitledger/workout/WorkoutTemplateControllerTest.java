package com.fitledger.workout;

import com.fitledger.exercise.ExerciseRepository;
import com.fitledger.user.User;
import com.fitledger.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class WorkoutTemplateControllerTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ExerciseRepository exerciseRepository;

    @Autowired
    private WorkoutSetEntryRepository workoutSetEntryRepository;

    @Test
    void startingATemplateCreatesSessionWithPlaceholderSets() {
        User user = userRepository.save(new User("template-tester", "template-tester@example.com"));
        String exerciseId = exerciseRepository.findById("Air_Bike").orElseThrow().getId();

        ResponseEntity<WorkoutTemplateResponse> templateResponse = restTemplate.postForEntity(
                "/api/users/" + user.getId() + "/templates",
                new WorkoutTemplateController.CreateTemplateRequest("Leg Day"),
                WorkoutTemplateResponse.class);
        assertThat(templateResponse.getStatusCode().is2xxSuccessful()).isTrue();
        Long templateId = templateResponse.getBody().id();

        ResponseEntity<WorkoutTemplateExerciseResponse> exerciseResponse = restTemplate.postForEntity(
                "/api/templates/" + templateId + "/exercises",
                new WorkoutTemplateController.AddTemplateExerciseRequest(exerciseId, 1, 3, 12, 20.0, null),
                WorkoutTemplateExerciseResponse.class);
        assertThat(exerciseResponse.getStatusCode().is2xxSuccessful()).isTrue();

        ResponseEntity<WorkoutSessionResponse> startResponse = restTemplate.postForEntity(
                "/api/templates/" + templateId + "/start",
                new WorkoutTemplateController.StartTemplateRequest(user.getId()),
                WorkoutSessionResponse.class);
        assertThat(startResponse.getStatusCode().is2xxSuccessful()).isTrue();
        Long sessionId = startResponse.getBody().id();

        List<WorkoutSetEntry> placeholderSets =
                workoutSetEntryRepository.findByWorkoutSessionIdOrderBySetNumberAsc(sessionId);
        assertThat(placeholderSets).hasSize(3);
        assertThat(placeholderSets).allSatisfy(set -> {
            assertThat(set.getReps()).isEqualTo(12);
            assertThat(set.getWeight()).isEqualTo(20.0);
            assertThat(set.getExercise().getId()).isEqualTo(exerciseId);
        });
    }
}
