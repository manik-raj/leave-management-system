package com.lms.auth;

import com.lms.employee.Employee;
import com.lms.employee.Role;
import com.lms.support.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthIntegrationTest extends IntegrationTestBase {

    @Test
    void protectedEndpointRequiresLogin() throws Exception {
        mvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void loginCreatesSessionUsedBySubsequentRequests() throws Exception {
        createEmployee("alice", Role.EMPLOYEE, null, 0);

        MockHttpSession session = login("alice");

        mvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alice"));
    }

    @Test
    void stateChangingRequestWithoutCsrfTokenIsRejected() throws Exception {
        createEmployee("alice", Role.EMPLOYEE, null, 0);
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"password\":\"Password@123\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CSRF_INVALID"));
    }

    @Test
    void wrongPasswordGivesGenericError() throws Exception {
        createEmployee("alice", Role.EMPLOYEE, null, 0);
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"password\":\"nope\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid username or password"));
    }

    @Test
    void accountIsLockedAfterFiveFailedAttempts() throws Exception {
        createEmployee("alice", Role.EMPLOYEE, null, 0);
        for (int i = 0; i < 4; i++) {
            mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"alice\",\"password\":\"bad\"}"))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"password\":\"bad\"}"))
                .andExpect(status().isLocked());
        // even the right password is refused while locked
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"password\":\"Password@123\"}"))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.code").value("ACCOUNT_LOCKED"));
    }

    @Test
    void employeeCannotEnterManagerPortal() throws Exception {
        createEmployee("alice", Role.EMPLOYEE, null, 0);
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"password\":\"Password@123\",\"portal\":\"MANAGER\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void employeeCannotCallManagerEndpoints() throws Exception {
        Employee boss = createEmployee("boss", Role.MANAGER, null, 0);
        createEmployee("alice", Role.EMPLOYEE, boss, 0);
        mvc.perform(get("/api/leaves/approvals").session(login("alice")))
                .andExpect(status().isForbidden());
    }

    @Test
    void newEmployeeMustChangeTemporaryPasswordFirst() throws Exception {
        createEmployee("boss", Role.MANAGER, null, 0);
        MockHttpSession bossSession = login("boss");

        var created = body(mvc.perform(post("/api/employees").session(bossSession).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Rohan Kapoor\",\"email\":\"rohan@test.io\",\"role\":\"EMPLOYEE\"}"))
                .andExpect(status().isCreated())
                .andReturn());
        String username = created.get("username").asText();
        String tempPassword = created.get("temporaryPassword").asText();
        assertThat(username).isEqualTo("rkapoor");

        MockHttpSession session = login(username, tempPassword);
        mvc.perform(get("/api/dashboard/employee").session(session))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));

        // weak password -> field-level validation error
        mvc.perform(post("/api/auth/change-password").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"%s\",\"newPassword\":\"weak\"}".formatted(tempPassword)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.newPassword").exists());

        mvc.perform(post("/api/auth/change-password").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"%s\",\"newPassword\":\"Better@Pass9\"}".formatted(tempPassword)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mustChangePassword").value(false));

        mvc.perform(get("/api/dashboard/employee").session(session))
                .andExpect(status().isOk());
    }

    @Test
    void logoutInvalidatesSession() throws Exception {
        createEmployee("alice", Role.EMPLOYEE, null, 0);
        MockHttpSession session = login("alice");

        mvc.perform(post("/api/auth/logout").session(session).with(csrf()))
                .andExpect(status().isNoContent());
        assertThat(session.isInvalid()).isTrue();
    }
}
