package com.lms.auth;

import com.lms.employee.Employee;
import com.lms.employee.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public final class AuthDtos {

    private AuthDtos() {
    }

    /** Which portal the user is logging into. A plain employee cannot enter the manager portal. */
    public enum Portal { EMPLOYEE, MANAGER }

    public record LoginRequest(@NotBlank String username, @NotBlank String password, Portal portal) {
    }

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank
            @Size(min = 8, max = 64, message = "must be 8-64 characters")
            @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).*$",
                    message = "must contain upper and lower case letters, a digit and a special character")
            String newPassword) {
    }

    public record MeResponse(Long id, String username, String fullName, String email, Role role,
                             String designation, Long managerId, String managerName, LocalDate joinedOn,
                             boolean mustChangePassword, boolean canManage) {
        public static MeResponse from(Employee e) {
            Employee m = e.getManager();
            return new MeResponse(e.getId(), e.getUsername(), e.getFullName(), e.getEmail(), e.getRole(),
                    e.getDesignation(), m == null ? null : m.getId(), m == null ? null : m.getFullName(),
                    e.getJoinedOn(), e.isMustChangePassword(), e.getRole().canManageTeam());
        }
    }
}
