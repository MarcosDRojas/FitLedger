package com.fitledger.exercise;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserFavoriteExerciseRepository extends JpaRepository<UserFavoriteExercise, Long> {

    Optional<UserFavoriteExercise> findByUserIdAndExerciseId(Long userId, String exerciseId);

    @Query("select f.exercise from UserFavoriteExercise f where f.user.id = :userId order by f.createdAt desc")
    List<Exercise> findFavoriteExercisesByUserId(@Param("userId") Long userId);
}
