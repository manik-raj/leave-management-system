package com.lms.employee;

import com.lms.support.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class EmployeeAdminIntegrationTest extends IntegrationTestBase {

    @Test
    void changingManagerCannotCreateCycle() throws Exception {
        Employee ceo = createEmployee("ceo", Role.ADMIN, null, 0);
        Employee vp = createEmployee("vp", Role.MANAGER, ceo, 0);
        Employee lead = createEmployee("lead", Role.MANAGER, vp, 0);

        // vp -> under lead would make: lead -> vp -> lead
        mvc.perform(patch("/api/employees/{id}/manager", vp.getId()).session(login("ceo")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"managerId\":%d}".formatted(lead.getId())))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("HIERARCHY_CYCLE"));
    }

    @Test
    void cannotDemoteManagerWithReports() throws Exception {
        Employee ceo = createEmployee("ceo", Role.ADMIN, null, 0);
        Employee vp = createEmployee("vp", Role.MANAGER, ceo, 0);
        createEmployee("dev", Role.EMPLOYEE, vp, 0);

        mvc.perform(patch("/api/employees/{id}/role", vp.getId()).session(login("ceo")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"EMPLOYEE\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("HAS_REPORTS"));
    }

    @Test
    void managerCannotCreateAdmin() throws Exception {
        Employee ceo = createEmployee("ceo", Role.ADMIN, null, 0);
        createEmployee("vp", Role.MANAGER, ceo, 0);

        mvc.perform(post("/api/employees").session(login("vp")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Eve Hacker\",\"email\":\"eve@test.io\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminOnlyEndpointsAreProtectedByUrlRule() throws Exception {
        Employee ceo = createEmployee("ceo", Role.ADMIN, null, 0);
        createEmployee("vp", Role.MANAGER, ceo, 0);
        MockHttpSession vp = login("vp");

        mvc.perform(post("/api/admin/jobs/monthly-accrual").session(vp).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/employees").session(vp))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/jobs/monthly-accrual").session(login("ceo")).with(csrf()))
                .andExpect(status().isOk());
    }

    @Test
    void orgChartIsATree() throws Exception {
        Employee ceo = createEmployee("ceo", Role.ADMIN, null, 0);
        Employee vp = createEmployee("vp", Role.MANAGER, ceo, 0);
        createEmployee("dev", Role.EMPLOYEE, vp, 0);

        mvc.perform(get("/api/employees/org-chart").session(login("dev")))
                .andExpect(jsonPath("$[0].fullName").value("ceo"))
                .andExpect(jsonPath("$[0].reports[0].fullName").value("vp"))
                .andExpect(jsonPath("$[0].reports[0].reports[0].fullName").value("dev"));
    }
}
