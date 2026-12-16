package com.lms.scheduler;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface JobRunRepository extends JpaRepository<JobRun, Long> {

    boolean existsByJobNameAndPeriod(String jobName, String period);

    Optional<JobRun> findTopByJobNameOrderByRanAtDesc(String jobName);
}
