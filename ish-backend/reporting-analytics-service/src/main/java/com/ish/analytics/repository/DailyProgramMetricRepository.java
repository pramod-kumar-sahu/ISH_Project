package com.ish.analytics.repository;

import com.ish.analytics.entity.DailyProgramMetric;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DailyProgramMetricRepository extends JpaRepository<DailyProgramMetric, Long> {

    Optional<DailyProgramMetric> findByMetricDateAndProgramType(LocalDate metricDate, String programType);

    List<DailyProgramMetric> findAllByOrderByMetricDateDescProgramTypeAsc();

    Page<DailyProgramMetric> findAllByOrderByMetricDateDescProgramTypeAsc(Pageable pageable);
}
