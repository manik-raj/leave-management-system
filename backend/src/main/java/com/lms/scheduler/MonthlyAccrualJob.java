package com.lms.scheduler;

import com.lms.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Triggers the accrual on a cron schedule, plus a catch-up at startup (server was down on the 1st?). */
@Component
public class MonthlyAccrualJob {

    private static final Logger log = LoggerFactory.getLogger(MonthlyAccrualJob.class);

    private final MonthlyAccrualService accrualService;
    private final AppProperties props;

    public MonthlyAccrualJob(MonthlyAccrualService accrualService, AppProperties props) {
        this.accrualService = accrualService;
        this.props = props;
    }

    @Scheduled(cron = "${app.accrual.cron}", zone = "${app.accrual.zone}")
    public void onSchedule() {
        runSafely();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void catchUpOnStartup() {
        if (props.accrual().shouldCatchUp()) {
            runSafely();
        }
    }

    private void runSafely() {
        try {
            var result = accrualService.runFor(accrualService.currentMonth());
            log.info("Accrual job: {}", result.message());
        } catch (DataIntegrityViolationException e) {
            // Another instance won the race and inserted the job_run row first.
            log.info("Accrual for this month was already executed by another instance");
        }
    }
}
