package com.fitledger.bodymetrics;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BodyMetricEntryRepository extends JpaRepository<BodyMetricEntry, Long> {

    List<BodyMetricEntry> findByUserIdOrderByRecordedAtAsc(Long userId);
}
