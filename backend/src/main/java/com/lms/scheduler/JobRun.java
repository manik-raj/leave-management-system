package com.lms.scheduler;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "job_run")
public class JobRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String jobName;

    @Column(nullable = false, length = 20)
    private String period;

    @Column(nullable = false)
    private Instant ranAt;

    @Column(length = 300)
    private String details;

    protected JobRun() {
    }

    public JobRun(String jobName, String period, Instant ranAt) {
        this.jobName = jobName;
        this.period = period;
        this.ranAt = ranAt;
    }

    public void setDetails(String details) {
        this.details = details;
    }

    public String getPeriod() {
        return period;
    }

    public Instant getRanAt() {
        return ranAt;
    }

    public String getDetails() {
        return details;
    }
}
