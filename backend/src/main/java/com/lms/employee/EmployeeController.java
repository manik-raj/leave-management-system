package com.lms.employee;

import com.lms.common.PageResponse;
import com.lms.employee.dto.EmployeeDtos.ChangeManagerRequest;
import com.lms.employee.dto.EmployeeDtos.CreateEmployeeRequest;
import com.lms.employee.dto.EmployeeDtos.CredentialsResponse;
import com.lms.employee.dto.EmployeeDtos.EmployeeResponse;
import com.lms.employee.dto.EmployeeDtos.OrgNode;
import com.lms.employee.dto.EmployeeDtos.TeamMemberResponse;
import com.lms.employee.dto.EmployeeDtos.UpdateRoleRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static com.lms.security.SecurityUtils.currentUserId;

@Tag(name = "Employees")
@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @Operation(summary = "My direct reports with their balances")
    @GetMapping("/team")
    @PreAuthorize("hasRole('MANAGER')")
    public List<TeamMemberResponse> team() {
        return employeeService.team(currentUserId());
    }

    @Operation(summary = "Create an employee; returns generated username + temporary password (shown once)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('MANAGER')")
    public CredentialsResponse create(@Valid @RequestBody CreateEmployeeRequest request) {
        return employeeService.create(currentUserId(), request);
    }

    @PatchMapping("/{id}/role")
    @PreAuthorize("hasRole('MANAGER')")
    public EmployeeResponse updateRole(@PathVariable Long id, @Valid @RequestBody UpdateRoleRequest request) {
        return employeeService.updateRole(currentUserId(), id, request.role());
    }

    @PostMapping("/{id}/reset-password")
    @PreAuthorize("hasRole('MANAGER')")
    public CredentialsResponse resetPassword(@PathVariable Long id) {
        return employeeService.resetPassword(currentUserId(), id);
    }

    @GetMapping("/managers")
    @PreAuthorize("hasRole('MANAGER')")
    public List<EmployeeResponse> managers() {
        return employeeService.managers();
    }

    @GetMapping("/org-chart")
    public List<OrgNode> orgChart() {
        return employeeService.orgChart();
    }

    // ---- admin only

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<EmployeeResponse> search(@RequestParam(required = false) String q,
                                                 @PageableDefault(size = 20, sort = "fullName") Pageable pageable) {
        return employeeService.search(q, pageable);
    }

    @PatchMapping("/{id}/manager")
    @PreAuthorize("hasRole('ADMIN')")
    public EmployeeResponse changeManager(@PathVariable Long id, @Valid @RequestBody ChangeManagerRequest request) {
        return employeeService.changeManager(id, request.managerId());
    }
}
