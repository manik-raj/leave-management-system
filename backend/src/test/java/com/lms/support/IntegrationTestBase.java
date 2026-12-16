package com.lms.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lms.balance.BalanceService;
import com.lms.balance.TransactionType;
import com.lms.employee.Employee;
import com.lms.employee.EmployeeRepository;
import com.lms.employee.Role;
import com.lms.leave.LeaveType;
import com.lms.leave.WorkingDayCalculator;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full-stack tests: real Spring context, real security filter chain, real H2 database (in-memory).
 * Users log in through the real endpoint and the resulting HTTP session is reused, like a browser would.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class IntegrationTestBase {

    protected static final String PASSWORD = "Password@123";

    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper json;
    @Autowired protected EmployeeRepository employees;
    @Autowired protected BalanceService balanceService;
    @Autowired protected PasswordEncoder encoder;
    @Autowired protected JdbcTemplate jdbc;
    @Autowired protected TransactionTemplate tx;

    @BeforeEach
    void cleanDatabase() {
        jdbc.execute("DELETE FROM notification");
        jdbc.execute("DELETE FROM balance_transaction");
        jdbc.execute("DELETE FROM leave_request");
        jdbc.execute("DELETE FROM leave_balance");
        jdbc.execute("DELETE FROM job_run");
        jdbc.execute("UPDATE employee SET manager_id = NULL");
        jdbc.execute("DELETE FROM employee");
    }

    protected Employee createEmployee(String username, Role role, Employee manager, int balanceEach) {
        return tx.execute(status -> {
            Employee e = employees.save(new Employee(username, username + "@test.io", username,
                    encoder.encode(PASSWORD), role, null, manager, LocalDate.now().minusYears(1)));
            balanceService.initialize(e);
            if (balanceEach > 0) {
                for (LeaveType t : LeaveType.values()) {
                    balanceService.credit(e, t, BigDecimal.valueOf(balanceEach), TransactionType.OPENING_BALANCE,
                            "test", null);
                }
            }
            return e;
        });
    }

    protected MockHttpSession login(String username) throws Exception {
        return login(username, PASSWORD);
    }

    protected MockHttpSession login(String username, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    protected JsonNode body(MvcResult result) throws Exception {
        return json.readTree(result.getResponse().getContentAsString());
    }

    protected String toJson(Object o) throws Exception {
        return json.writeValueAsString(o);
    }

    /** Next Monday-Friday date at least {@code daysAhead} days from today. */
    protected static LocalDate workday(int daysAhead) {
        LocalDate d = LocalDate.now().plusDays(daysAhead);
        while (WorkingDayCalculator.isWeekend(d)) {
            d = d.plusDays(1);
        }
        return d;
    }
}
