package com.lms.dashboard;

import com.lms.dashboard.DashboardService.EmployeeDashboard;
import com.lms.dashboard.DashboardService.ManagerDashboard;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.lms.security.SecurityUtils.currentUserId;

@Tag(name = "Dashboard")
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/employee")
    public EmployeeDashboard employee() {
        return dashboardService.employee(currentUserId());
    }

    @GetMapping("/manager")
    @PreAuthorize("hasRole('MANAGER')")
    public ManagerDashboard manager() {
        return dashboardService.manager(currentUserId());
    }
}
