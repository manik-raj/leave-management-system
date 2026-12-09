package com.lms.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Type-safe binding of the {@code app.*} properties in application.yml. */
@ConfigurationProperties(prefix = "app")
public record AppProperties(Seed seed, Security security, Accrual accrual) {

    public record Seed(boolean enabled) {
    }

    public record Security(int maxFailedAttempts, int lockDurationMinutes) {
    }

    public record Accrual(String cron, String zone, Boolean catchUpOnStartup) {
        public boolean shouldCatchUp() {
            return catchUpOnStartup == null || catchUpOnStartup;
        }
    }
}
