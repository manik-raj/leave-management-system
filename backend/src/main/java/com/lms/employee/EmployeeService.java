package com.lms.employee;

import com.lms.balance.BalanceService;
import com.lms.common.PageResponse;
import com.lms.common.exception.BusinessException;
import com.lms.common.exception.NotFoundException;
import com.lms.employee.dto.EmployeeDtos.CreateEmployeeRequest;
import com.lms.employee.dto.EmployeeDtos.CredentialsResponse;
import com.lms.employee.dto.EmployeeDtos.EmployeeResponse;
import com.lms.employee.dto.EmployeeDtos.OrgNode;
import com.lms.employee.dto.EmployeeDtos.TeamMemberResponse;
import com.lms.leave.LeaveRequestRepository;
import com.lms.leave.LeaveStatus;
import com.lms.security.AccessPolicy;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class EmployeeService {

    private final EmployeeRepository employees;
    private final LeaveRequestRepository leaves;
    private final BalanceService balanceService;
    private final CredentialGenerator credentials;
    private final PasswordEncoder passwordEncoder;
    private final AccessPolicy accessPolicy;
    private final Clock clock;

    public EmployeeService(EmployeeRepository employees, LeaveRequestRepository leaves, BalanceService balanceService,
                           CredentialGenerator credentials, PasswordEncoder passwordEncoder,
                           AccessPolicy accessPolicy, Clock clock) {
        this.employees = employees;
        this.leaves = leaves;
        this.balanceService = balanceService;
        this.credentials = credentials;
        this.passwordEncoder = passwordEncoder;
        this.accessPolicy = accessPolicy;
        this.clock = clock;
    }

    /**
     * A manager creates an employee who reports to them (an admin may choose any manager).
     * Username and a temporary password are generated; the user must change it at first login.
     */
    public CredentialsResponse create(Long actorId, CreateEmployeeRequest request) {
        Employee actor = get(actorId);
        if (request.role() == Role.ADMIN && actor.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Only an admin can create another admin");
        }
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (employees.existsByEmailIgnoreCase(email)) {
            throw new BusinessException("DUPLICATE_EMAIL", "An employee with this email already exists");
        }

        Employee manager = actor;
        if (request.managerId() != null && !request.managerId().equals(actorId)) {
            if (actor.getRole() != Role.ADMIN) {
                throw new AccessDeniedException("You can only add employees to your own team");
            }
            manager = get(request.managerId());
            requireCanHaveReports(manager);
        }

        String username = credentials.username(request.fullName(), employees::existsByUsernameIgnoreCase);
        String tempPassword = credentials.temporaryPassword();
        Employee employee = new Employee(request.fullName().trim(), email, username,
                passwordEncoder.encode(tempPassword), request.role(), blankToNull(request.designation()), manager,
                request.joinedOn() != null ? request.joinedOn() : LocalDate.now(clock));
        employee.changePassword(employee.getPasswordHash(), true);
        employees.save(employee);
        balanceService.initialize(employee);

        return new CredentialsResponse(EmployeeResponse.from(employee), username, tempPassword);
    }

    public EmployeeResponse updateRole(Long actorId, Long employeeId, Role role) {
        Employee actor = get(actorId);
        Employee target = get(employeeId);
        accessPolicy.assertCanManage(actor, target);
        if (role == Role.ADMIN && actor.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Only an admin can grant the admin role");
        }
        if (!role.canManageTeam() && employees.countByManagerId(target.getId()) > 0) {
            throw new BusinessException("HAS_REPORTS",
                    target.getFullName() + " still has direct reports. Reassign them before changing the role.");
        }
        target.setRole(role);
        return EmployeeResponse.from(target);
    }

    public CredentialsResponse resetPassword(Long actorId, Long employeeId) {
        Employee actor = get(actorId);
        Employee target = get(employeeId);
        accessPolicy.assertCanManage(actor, target);
        String tempPassword = credentials.temporaryPassword();
        target.changePassword(passwordEncoder.encode(tempPassword), true);
        target.registerSuccessfulLogin(); // also unlocks a locked account
        return new CredentialsResponse(EmployeeResponse.from(target), target.getUsername(), tempPassword);
    }

    /** Admin moves an employee under another manager. Must not create a cycle in the hierarchy. */
    public EmployeeResponse changeManager(Long employeeId, Long newManagerId) {
        Employee employee = get(employeeId);
        Employee newManager = get(newManagerId);
        requireCanHaveReports(newManager);
        if (employee.getManager() == null) {
            throw new BusinessException("ROOT_EMPLOYEE", "The top of the hierarchy cannot be moved");
        }
        // Walk up from the new manager to the root. If we meet the employee, the new manager is in the
        // employee's own sub-tree and the change would create a loop (A -> B -> A).
        for (Employee cursor = newManager; cursor != null; cursor = cursor.getManager()) {
            if (cursor.getId().equals(employee.getId())) {
                throw new BusinessException("HIERARCHY_CYCLE",
                        newManager.getFullName() + " reports (directly or indirectly) to " + employee.getFullName());
            }
        }
        employee.setManager(newManager);
        return EmployeeResponse.from(employee);
    }

    @Transactional(readOnly = true)
    public List<TeamMemberResponse> team(Long managerId) {
        List<Employee> reports = employees.findByManagerIdOrderByFullName(managerId);
        List<Long> ids = reports.stream().map(Employee::getId).toList();
        var balances = balanceService.balancesOf(ids); // one query for all members (no N+1)
        Map<Long, Long> reportCounts = ids.isEmpty() ? Map.of() : employees.countReportsByManager(ids).stream()
                .collect(Collectors.toMap(EmployeeRepository.ReportCount::managerId,
                        EmployeeRepository.ReportCount::count));
        LocalDate today = LocalDate.now(clock);
        Set<Long> onLeave = leaves.findTeamLeavesInRange(managerId, EnumSet.of(LeaveStatus.APPROVED,
                        LeaveStatus.CANCELLATION_PENDING), today, today).stream()
                .map(l -> l.getEmployee().getId())
                .collect(Collectors.toSet());
        return reports.stream()
                .map(e -> new TeamMemberResponse(EmployeeResponse.from(e),
                        balances.getOrDefault(e.getId(), Map.of()),
                        reportCounts.getOrDefault(e.getId(), 0L),
                        onLeave.contains(e.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<EmployeeResponse> search(String query, Pageable pageable) {
        return PageResponse.of(employees.search(query == null ? "" : query.trim(), pageable), EmployeeResponse::from);
    }

    @Transactional(readOnly = true)
    public List<EmployeeResponse> managers() {
        return employees.findAllWithManager().stream()
                .filter(e -> e.getRole().canManageTeam())
                .sorted(Comparator.comparing(Employee::getFullName))
                .map(EmployeeResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public EmployeeResponse profile(Long id) {
        return EmployeeResponse.from(get(id));
    }

    /**
     * Builds the whole org tree from ONE query: load everybody, group by manager id in memory,
     * then assemble recursively from the root(s). O(n) instead of one query per node.
     */
    @Transactional(readOnly = true)
    public List<OrgNode> orgChart() {
        List<Employee> all = employees.findAllWithManager();
        Map<Long, List<Employee>> byManager = new HashMap<>();
        List<Employee> roots = new ArrayList<>();
        for (Employee e : all) {
            if (e.getManager() == null) {
                roots.add(e);
            } else {
                byManager.computeIfAbsent(e.getManager().getId(), k -> new ArrayList<>()).add(e);
            }
        }
        return roots.stream().map(r -> toNode(r, byManager)).toList();
    }

    private OrgNode toNode(Employee e, Map<Long, List<Employee>> byManager) {
        List<OrgNode> children = byManager.getOrDefault(e.getId(), List.of()).stream()
                .sorted(Comparator.comparing(Employee::getFullName))
                .map(c -> toNode(c, byManager))
                .toList();
        return new OrgNode(e.getId(), e.getFullName(), e.getDesignation(), e.getRole(), children);
    }

    // ---------------------------------------------------------------------------------------------

    private void requireCanHaveReports(Employee manager) {
        if (!manager.getRole().canManageTeam()) {
            throw new BusinessException("NOT_A_MANAGER", manager.getFullName() + " is not a manager");
        }
    }

    private Employee get(Long id) {
        return employees.findById(id).orElseThrow(() -> NotFoundException.of("Employee", id));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
