package com.lms.auth;

import com.lms.auth.AuthDtos.ChangePasswordRequest;
import com.lms.auth.AuthDtos.LoginRequest;
import com.lms.auth.AuthDtos.MeResponse;
import com.lms.auth.AuthDtos.Portal;
import com.lms.common.exception.BusinessException;
import com.lms.common.exception.NotFoundException;
import com.lms.config.AppProperties;
import com.lms.employee.Employee;
import com.lms.employee.EmployeeRepository;
import com.lms.security.AppUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository contextRepository;
    private final EmployeeRepository employees;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties props;
    private final Clock clock;
    private final SecurityContextHolderStrategy contextHolder = SecurityContextHolder.getContextHolderStrategy();

    public AuthService(AuthenticationManager authenticationManager, SecurityContextRepository contextRepository,
                       EmployeeRepository employees, PasswordEncoder passwordEncoder, AppProperties props,
                       Clock clock) {
        this.authenticationManager = authenticationManager;
        this.contextRepository = contextRepository;
        this.employees = employees;
        this.passwordEncoder = passwordEncoder;
        this.props = props;
        this.clock = clock;
    }

    /**
     * 1. Verify username/password with Spring's AuthenticationManager (BCrypt compare).
     * 2. Count failed attempts and lock the account for a while after too many (brute-force protection).
     * 3. On success: new session id (anti session-fixation) and store the SecurityContext in the session.
     */
    @Transactional(noRollbackFor = AuthenticationException.class)
    public MeResponse login(LoginRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        Employee employee = employees.findByUsernameIgnoreCase(request.username().trim()).orElse(null);
        Instant now = Instant.now(clock);

        if (employee != null && employee.isLocked(now)) {
            throw lockedException(employee);
        }

        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(request.username().trim(), request.password()));
        } catch (BadCredentialsException ex) {
            if (employee != null) {
                employee.registerFailedLogin(props.security().maxFailedAttempts(),
                        Duration.ofMinutes(props.security().lockDurationMinutes()), now);
                log.warn("Failed login for user '{}' (attempt recorded)", employee.getUsername());
                if (employee.isLocked(now)) {
                    throw lockedException(employee);
                }
            }
            throw ex;
        }

        AppUserDetails principal = (AppUserDetails) authentication.getPrincipal();
        if (request.portal() == Portal.MANAGER && !principal.getRole().canManageTeam()) {
            throw new AccessDeniedException("This account does not have manager access. Please use the Employee portal.");
        }

        employee = employees.findById(principal.getId()).orElseThrow();
        employee.registerSuccessfulLogin();

        // Session fixation defence: an attacker who planted a session id before login can't reuse it.
        if (httpRequest.getSession(false) != null) {
            httpRequest.changeSessionId();
        }
        SecurityContext context = contextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        contextHolder.setContext(context);
        contextRepository.saveContext(context, httpRequest, httpResponse); // -> HttpSession

        log.info("User '{}' logged in ({} portal)", principal.getUsername(),
                request.portal() == null ? Portal.EMPLOYEE : request.portal());
        return MeResponse.from(employee);
    }

    @Transactional(readOnly = true)
    public MeResponse me(Long userId) {
        return MeResponse.from(employees.findById(userId).orElseThrow(() -> NotFoundException.of("Employee", userId)));
    }

    @Transactional
    public MeResponse changePassword(Long userId, ChangePasswordRequest request,
                                     HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        Employee employee = employees.findById(userId).orElseThrow(() -> NotFoundException.of("Employee", userId));
        if (!passwordEncoder.matches(request.currentPassword(), employee.getPasswordHash())) {
            throw new BusinessException("WRONG_PASSWORD", "Current password is incorrect");
        }
        if (passwordEncoder.matches(request.newPassword(), employee.getPasswordHash())) {
            throw new BusinessException("SAME_PASSWORD", "New password must be different from the current one");
        }
        employee.changePassword(passwordEncoder.encode(request.newPassword()), false);

        // Update the principal held in the session so the "must change password" gate opens,
        // and rotate the session id after a privilege-relevant change.
        Authentication auth = contextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AppUserDetails principal) {
            principal.passwordChanged();
            httpRequest.changeSessionId();
            contextRepository.saveContext(contextHolder.getContext(), httpRequest, httpResponse);
        }
        return MeResponse.from(employee);
    }

    private LockedException lockedException(Employee employee) {
        String until = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.of(props.accrual().zone()))
                .format(employee.getLockedUntil());
        return new LockedException("Too many failed attempts. Account locked until " + until
                + ". Try again later or ask your manager to reset your password.");
    }
}
