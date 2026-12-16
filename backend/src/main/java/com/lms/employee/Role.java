package com.lms.employee;

/**
 * Roles form a hierarchy (see SecurityConfig#roleHierarchy): ADMIN > MANAGER > EMPLOYEE.
 * A manager is also an employee, so everything an employee can do a manager can do too.
 */
public enum Role {
    EMPLOYEE,
    MANAGER,
    ADMIN;

    public boolean canManageTeam() {
        return this == MANAGER || this == ADMIN;
    }

    public String authority() {
        return "ROLE_" + name();
    }
}
