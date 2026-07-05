package com.fitledger.exercise;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ExerciseRepository extends JpaRepository<Exercise, String> {

    @Query("""
            select distinct e from Exercise e
            left join e.primaryMuscles pm
            left join e.secondaryMuscles sm
            where (:muscle is null or pm = :muscle or sm = :muscle)
            and (:category is null or e.category = :category)
            and (:equipment is null or e.equipment = :equipment)
            and (:q is null or lower(e.name) like lower(concat('%', :q, '%')))
            """)
    List<Exercise> search(
            @Param("muscle") String muscle,
            @Param("category") String category,
            @Param("equipment") String equipment,
            @Param("q") String q);
}
