package com.lms.security;

import com.lms.employee.Employee;
import com.lms.employee.Role;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

/**
 * The principal stored in the HTTP session after login.
 * Kept small and Serializable (sessions can be persisted / replicated) and it implements
 * {@link CredentialsContainer} so Spring erases the password hash right after authentication:
 * the session never holds the password.
 */
public final class AppUserDetails implements UserDetails, CredentialsContainer {

    private final Long id;
    private final String username;
    private final String fullName;
    private final Role role;
    private final boolean active;
    private final Instant lockedUntil;
    private boolean mustChangePassword;
    private String password;

    private AppUserDetails(Long id, String username, String fullName, Role role, boolean active,
                           Instant lockedUntil, boolean mustChangePassword, String password) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.role = role;
        this.active = active;
        this.lockedUntil = lockedUntil;
        this.mustChangePassword = mustChangePassword;
        this.password = password;
    }

    public static AppUserDetails from(Employee e) {
        return new AppUserDetails(e.getId(), e.getUsername(), e.getFullName(), e.getRole(), e.isActive(),
                e.getLockedUntil(), e.isMustChangePassword(), e.getPasswordHash());
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public Role getRole() {
        return role;
    }

    public boolean isMustChangePassword() {
        return mustChangePassword;
    }

    public void passwordChanged() {
        this.mustChangePassword = false;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(role.authority()));
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonLocked() {
        return lockedUntil == null || lockedUntil.isBefore(Instant.now());
    }

    @Override
    public boolean isEnabled() {
        return active;
    }

    @Override
    public void eraseCredentials() {
        this.password = null;
    }
}
