package com.lms.employee.dto;

import com.lms.employee.Employee;
import com.lms.employee.Role;
import com.lms.leave.LeaveType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class EmployeeDtos {

    private EmployeeDtos() {
    }

    public record EmployeeResponse(Long id, String fullName, String email, String username, Role role,
                                   String designation, Long managerId, String managerName,
                                   LocalDate joinedOn, boolean active) {
        public static EmployeeResponse from(Employee e) {
            Employee m = e.getManager();
            return new EmployeeResponse(e.getId(), e.getFullName(), e.getEmail(), e.getUsername(), e.getRole(),
                    e.getDesignation(), m == null ? null : m.getId(), m == null ? null : m.getFullName(),
                    e.getJoinedOn(), e.isActive());
        }
    }

    public record TeamMemberResponse(EmployeeResponse employee, Map<LeaveType, BigDecimal> balances,
                                     long directReports, boolean onLeaveToday) {
    }

    public record CreateEmployeeRequest(
            @NotBlank @Size(min = 2, max = 100) String fullName,
            @NotBlank @Email @Size(max = 150) String email,
            @Size(max = 100) String designation,
            @NotNull Role role,
            Long managerId,
            LocalDate joinedOn) {
    }

    /** Returned ONCE: the temporary password is never stored in plain text and can't be fetched again. */
    public record CredentialsResponse(EmployeeResponse employee, String username, String temporaryPassword) {
    }

    public record UpdateRoleRequest(@NotNull Role role) {
    }

    public record ChangeManagerRequest(@NotNull Long managerId) {
    }

    public record OrgNode(Long id, String fullName, String designation, Role role, List<OrgNode> reports) {
    }
}
