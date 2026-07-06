package com.fitledger.exercise;

import com.fitledger.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(name = "user_favorite_exercises", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "exercise_id"}))
public class UserFavoriteExercise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exercise_id", nullable = false)
    private Exercise exercise;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected UserFavoriteExercise() {
        // required by JPA
    }

    public UserFavoriteExercise(User user, Exercise exercise) {
        this.user = user;
        this.exercise = exercise;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public Exercise getExercise() {
        return exercise;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
