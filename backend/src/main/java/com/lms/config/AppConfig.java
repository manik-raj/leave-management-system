package com.lms.config;

import com.lms.security.AppUserDetails;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Clock;
import java.time.ZoneId;
import java.util.Optional;

@Configuration
@EnableScheduling
@EnableJpaAuditing(auditorAwareRef = "auditorAware")
public class AppConfig {

    /**
     * Inject a Clock instead of calling LocalDate.now() directly: tests can use a fixed clock
     * to make date-based logic (past dates, monthly accrual) deterministic.
     */
    @Bean
    Clock clock(AppProperties props) {
        return Clock.system(ZoneId.of(props.accrual().zone()));
    }

    /** Fills @CreatedBy with the logged-in username ("system" for scheduled jobs). */
    @Bean
    AuditorAware<String> auditorAware() {
        return () -> {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getPrincipal() instanceof AppUserDetails user) {
                return Optional.of(user.getUsername());
            }
            return Optional.of("system");
        };
    }

    @Bean
    OpenAPI openApi() {
        return new OpenAPI().info(new Info()
                .title("Leave Management System API")
                .version("1.0")
                .description("Session-cookie authenticated REST API. Log in via POST /api/auth/login; "
                        + "state-changing requests need the X-XSRF-TOKEN header (value of the XSRF-TOKEN cookie)."));
    }
}
