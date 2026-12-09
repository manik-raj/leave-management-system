package com.lms.security;

import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** Access to the logged-in user (read from the SecurityContext, which Spring restores from the session). */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static AppUserDetails currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AppUserDetails user) {
            return user;
        }
        throw new AuthenticationCredentialsNotFoundException("Not logged in");
    }

    public static Long currentUserId() {
        return currentUser().getId();
    }
}
