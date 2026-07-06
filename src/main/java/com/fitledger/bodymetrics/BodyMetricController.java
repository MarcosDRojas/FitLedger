package com.fitledger.bodymetrics;

import com.fitledger.user.User;
import com.fitledger.user.UserRepository;
import jakarta.validation.Valid;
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
public class BodyMetricController {

    private final UserRepository userRepository;
    private final BodyMetricEntryRepository bodyMetricEntryRepository;

    public BodyMetricController(UserRepository userRepository, BodyMetricEntryRepository bodyMetricEntryRepository) {
        this.userRepository = userRepository;
        this.bodyMetricEntryRepository = bodyMetricEntryRepository;
    }

    @PostMapping("/api/users/{userId}/body-metrics")
    public ResponseEntity<BodyMetricEntryResponse> createEntry(
            @PathVariable Long userId, @Valid @RequestBody CreateBodyMetricRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User " + userId + " not found"));

        BodyMetricEntry entry = new BodyMetricEntry(user, request.weightKg());
        entry.setWaistCm(request.waistCm());
        entry.setChestCm(request.chestCm());
        entry.setHipsCm(request.hipsCm());
        entry.setNotes(request.notes());

        BodyMetricEntry saved = bodyMetricEntryRepository.save(entry);
        return ResponseEntity.status(HttpStatus.CREATED).body(BodyMetricEntryResponse.from(saved));
    }

    @GetMapping("/api/users/{userId}/body-metrics")
    public List<BodyMetricEntryResponse> listEntries(@PathVariable Long userId) {
        return bodyMetricEntryRepository.findByUserIdOrderByRecordedAtAsc(userId).stream()
                .map(BodyMetricEntryResponse::from)
                .toList();
    }

    @DeleteMapping("/api/body-metrics/{id}")
    public ResponseEntity<Void> deleteEntry(@PathVariable Long id) {
        BodyMetricEntry entry = bodyMetricEntryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Body metric entry " + id + " not found"));
        bodyMetricEntryRepository.delete(entry);
        return ResponseEntity.noContent().build();
    }

    public record CreateBodyMetricRequest(
            @NotNull Double weightKg,
            Double waistCm,
            Double chestCm,
            Double hipsCm,
            String notes) {
    }
}
