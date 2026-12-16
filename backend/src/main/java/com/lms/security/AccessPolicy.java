package com.lms.security;

import com.lms.employee.Employee;
import com.lms.employee.Role;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/**
 * Data-level authorization ("can THIS manager act on THAT employee?").
 * Role checks (@PreAuthorize) answer "may a manager call this endpoint at all";
 * this class answers the ownership question, which roles alone cannot.
 */
@Component
public class AccessPolicy {

    /** A manager acts on their direct reports; an admin may act on anyone. Nobody acts on themselves. */
    public boolean canManage(Employee actor, Employee target) {
        if (actor.getId().equals(target.getId())) {
            return false;
        }
        if (actor.getRole() == Role.ADMIN) {
            return true;
        }
        return actor.getRole().canManageTeam() && actor.isDirectManagerOf(target);
    }

    public void assertCanManage(Employee actor, Employee target) {
        if (actor.getId().equals(target.getId())) {
            throw new AccessDeniedException("You cannot perform this action on your own account");
        }
        if (!canManage(actor, target)) {
            throw new AccessDeniedException("You can only manage employees who report directly to you");
        }
    }
}
