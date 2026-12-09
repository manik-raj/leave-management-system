package com.lms.leave;

import com.lms.employee.Employee;
import com.lms.employee.Role;
import com.lms.leave.dto.LeaveDtos.ApplyLeaveRequest;
import com.lms.support.IntegrationTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** End-to-end leave lifecycle over HTTP, checking that balances and the ledger stay consistent. */
class LeaveFlowIntegrationTest extends IntegrationTestBase {

    Employee manager;
    Employee employee;

    @BeforeEach
    void setUpOrg() {
        Employee ceo = createEmployee("ceo", Role.ADMIN, null, 10);
        manager = createEmployee("manager", Role.MANAGER, ceo, 10);
        employee = createEmployee("emp", Role.EMPLOYEE, manager, 5);
        createEmployee("other", Role.MANAGER, ceo, 10);
    }

    @Test
    void applyApproveCancelFlowKeepsBalanceConsistent() throws Exception {
        MockHttpSession emp = login("emp");
        MockHttpSession mgr = login("manager");
        LocalDate day = workday(10);

        long leaveId = apply(emp, LeaveType.CASUAL, day, day);
        assertBalance(emp, "CASUAL", 4.0);                      // deducted on apply

        mvc.perform(get("/api/leaves/approvals").session(mgr))
                .andExpect(jsonPath("$.content[0].id").value(leaveId));

        mvc.perform(post("/api/leaves/{id}/approve", leaveId).session(mgr).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"remarks\":\"ok\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
        assertBalance(emp, "CASUAL", 4.0);                      // approval doesn't change balance

        mvc.perform(post("/api/leaves/{id}/cancel", leaveId).session(emp).with(csrf()))
                .andExpect(jsonPath("$.status").value("CANCELLATION_PENDING"));
        assertBalance(emp, "CASUAL", 4.0);                      // still held until manager agrees

        mvc.perform(post("/api/leaves/{id}/approve", leaveId).session(mgr).with(csrf()))
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        assertBalance(emp, "CASUAL", 5.0);                      // refunded

        // ledger: 4 opening-balance rows (one per type) + "applied -1" + "cancel refund +1"
        mvc.perform(get("/api/balances/me/transactions").session(emp))
                .andExpect(jsonPath("$.totalElements").value(6))
                .andExpect(jsonPath("$.content[0].type").value("LEAVE_CANCELLED_REFUND"))
                .andExpect(jsonPath("$.content[1].type").value("LEAVE_APPLIED"));
    }

    @Test
    void rejectReturnsDaysAndNotifiesEmployee() throws Exception {
        MockHttpSession emp = login("emp");
        MockHttpSession mgr = login("manager");
        LocalDate day = workday(5);

        long leaveId = apply(emp, LeaveType.SICK, day, day);
        mvc.perform(post("/api/leaves/{id}/reject", leaveId).session(mgr).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"remarks\":\"Release week\"}"))
                .andExpect(jsonPath("$.status").value("REJECTED"));
        assertBalance(emp, "SICK", 5.0);

        mvc.perform(get("/api/notifications").session(emp))
                .andExpect(jsonPath("$[0].title").value("Leave rejected"));
        mvc.perform(get("/api/notifications").session(mgr))
                .andExpect(jsonPath("$[0].title").value("New leave request"));
    }

    @Test
    void cannotApplyForMoreThanBalance() throws Exception {
        MockHttpSession emp = login("emp");
        LocalDate start = workday(7);
        mvc.perform(post("/api/leaves").session(emp).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(new ApplyLeaveRequest(LeaveType.EARNED, start, start.plusDays(13), false, "Long trip"))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_BALANCE"));
        assertBalance(emp, "EARNED", 5.0);                      // transaction rolled back
    }

    @Test
    void cannotApplyForOverlappingDates() throws Exception {
        MockHttpSession emp = login("emp");
        LocalDate day = workday(10);
        apply(emp, LeaveType.CASUAL, day, day);
        mvc.perform(post("/api/leaves").session(emp).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(new ApplyLeaveRequest(LeaveType.SICK, day, day, false, "again"))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("OVERLAPPING_LEAVE"));
    }

    @Test
    void onlyTheDirectManagerCanDecide() throws Exception {
        MockHttpSession emp = login("emp");
        LocalDate day = workday(3);
        long leaveId = apply(emp, LeaveType.CASUAL, day, day);

        mvc.perform(post("/api/leaves/{id}/approve", leaveId).session(login("other")).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void managerGrantsBalanceToDirectReportOnly() throws Exception {
        MockHttpSession mgr = login("manager");
        mvc.perform(post("/api/balances/grant").session(mgr).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeeId\":%d,\"leaveType\":\"FLEXI\",\"days\":2,\"reason\":\"Weekend support\"}"
                                .formatted(employee.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(7.0));

        mvc.perform(post("/api/balances/grant").session(login("other")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeeId\":%d,\"leaveType\":\"FLEXI\",\"days\":2,\"reason\":\"x\"}"
                                .formatted(employee.getId())))
                .andExpect(status().isForbidden());
    }

    // ---------------------------------------------------------------------------------------------

    private long apply(MockHttpSession session, LeaveType type, LocalDate start, LocalDate end) throws Exception {
        var result = mvc.perform(post("/api/leaves").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(new ApplyLeaveRequest(type, start, end, false, "Personal work"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();
        return body(result).get("id").asLong();
    }

    private void assertBalance(MockHttpSession session, String type, double expected) throws Exception {
        var balances = body(mvc.perform(get("/api/balances/me").session(session)).andReturn());
        for (var b : balances) {
            if (b.get("leaveType").asText().equals(type)) {
                assertThat(b.get("balance").asDouble()).isEqualTo(expected);
                return;
            }
        }
        throw new AssertionError("No balance for " + type);
    }
}
