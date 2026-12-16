package com.lms.leave;

import com.lms.balance.BalanceService;
import com.lms.balance.TransactionType;
import com.lms.common.exception.BusinessException;
import com.lms.employee.Employee;
import com.lms.employee.EmployeeRepository;
import com.lms.employee.Role;
import com.lms.leave.dto.LeaveDtos.ApplyLeaveRequest;
import com.lms.leave.dto.LeaveDtos.LeaveResponse;
import com.lms.security.AccessPolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Pure unit tests: no Spring context, collaborators mocked, time fixed with a Clock. */
@ExtendWith(MockitoExtension.class)
class LeaveServiceTest {

    // "Today" is Wednesday 2026-12-09 for every test.
    static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-09T06:00:00Z"), ZoneId.of("Asia/Kolkata"));
    static final LocalDate TODAY = LocalDate.now(CLOCK);

    @Mock LeaveRequestRepository leaves;
    @Mock EmployeeRepository employees;
    @Mock BalanceService balanceService;
    @Mock WorkingDayCalculator calculator;
    @Mock ApplicationEventPublisher events;

    LeaveService service;
    Employee ceo;
    Employee manager;
    Employee employee;
    Employee stranger;

    @BeforeEach
    void setUp() {
        service = new LeaveService(leaves, employees, balanceService, calculator, new AccessPolicy(), events, CLOCK);
        ceo = employee(1L, "Ceo", Role.ADMIN, null);
        manager = employee(2L, "Manager", Role.MANAGER, ceo);
        employee = employee(3L, "Employee", Role.EMPLOYEE, manager);
        stranger = employee(4L, "Other Manager", Role.MANAGER, ceo);
    }

    @Nested
    class Apply {

        @Test
        void createsPendingRequestAndDeductsBalance() {
            givenEmployee(employee);
            when(calculator.chargeableDays(any(), any(), anyBoolean())).thenReturn(new BigDecimal("2.0"));
            when(leaves.existsOverlapping(anyLong(), any(), any(), any())).thenReturn(false);

            LeaveResponse result = service.apply(3L, request(TODAY.plusDays(5), TODAY.plusDays(6), false));

            assertThat(result.status()).isEqualTo(LeaveStatus.PENDING);
            assertThat(result.days()).isEqualByComparingTo("2");
            verify(balanceService).debitForLeave(any(LeaveRequest.class));
            ArgumentCaptor<LeaveEvent> event = ArgumentCaptor.forClass(LeaveEvent.class);
            verify(events).publishEvent(event.capture());
            assertThat(event.getValue().type()).isEqualTo(LeaveEvent.Type.APPLIED);
            assertThat(event.getValue().managerId()).isEqualTo(2L);
        }

        @Test
        void autoApprovesWhenEmployeeHasNoManager() {
            givenEmployee(ceo);
            when(calculator.chargeableDays(any(), any(), anyBoolean())).thenReturn(new BigDecimal("1.0"));

            LeaveResponse result = service.apply(1L, request(TODAY.plusDays(1), TODAY.plusDays(1), false));

            assertThat(result.status()).isEqualTo(LeaveStatus.APPROVED);
        }

        @Test
        void rejectsPastStartDate() {
            givenEmployee(employee);
            assertBusinessError(() -> service.apply(3L, request(TODAY.minusDays(1), TODAY, false)), "PAST_DATE");
        }

        @Test
        void rejectsEndBeforeStart() {
            givenEmployee(employee);
            assertBusinessError(() -> service.apply(3L, request(TODAY.plusDays(3), TODAY.plusDays(2), false)),
                    "INVALID_DATES");
        }

        @Test
        void rejectsHalfDaySpanningSeveralDates() {
            givenEmployee(employee);
            assertBusinessError(() -> service.apply(3L, request(TODAY.plusDays(1), TODAY.plusDays(2), true)),
                    "INVALID_HALF_DAY");
        }

        @Test
        void rejectsOverlappingRequest() {
            givenEmployee(employee);
            when(calculator.chargeableDays(any(), any(), anyBoolean())).thenReturn(BigDecimal.ONE);
            when(leaves.existsOverlapping(anyLong(), any(), any(), any())).thenReturn(true);

            assertBusinessError(() -> service.apply(3L, request(TODAY.plusDays(1), TODAY.plusDays(1), false)),
                    "OVERLAPPING_LEAVE");
            verify(balanceService, never()).debitForLeave(any());
        }

        @Test
        void rejectsWeekendOnlyRange() {
            givenEmployee(employee);
            when(calculator.chargeableDays(any(), any(), anyBoolean())).thenReturn(BigDecimal.ZERO);
            assertBusinessError(() -> service.apply(3L, request(TODAY.plusDays(3), TODAY.plusDays(4), false)),
                    "NO_WORKING_DAYS");
        }
    }

    @Nested
    class Cancel {

        @Test
        void pendingLeaveIsCancelledAndRefunded() {
            LeaveRequest leave = givenLeave(LeaveStatus.PENDING, TODAY.plusDays(3));

            LeaveResponse result = service.cancel(3L, 10L);

            assertThat(result.status()).isEqualTo(LeaveStatus.CANCELLED);
            verify(balanceService).refundForLeave(leave, TransactionType.LEAVE_CANCELLED_REFUND, employee);
        }

        @Test
        void approvedLeaveNeedsManagerApprovalToCancel() {
            givenLeave(LeaveStatus.APPROVED, TODAY.plusDays(3));

            LeaveResponse result = service.cancel(3L, 10L);

            assertThat(result.status()).isEqualTo(LeaveStatus.CANCELLATION_PENDING);
            verify(balanceService, never()).refundForLeave(any(), any(), any());
        }

        @Test
        void approvedLeaveThatAlreadyStartedCannotBeCancelled() {
            givenLeave(LeaveStatus.APPROVED, TODAY);
            assertBusinessError(() -> service.cancel(3L, 10L), "LEAVE_ALREADY_STARTED");
        }

        @Test
        void cannotCancelSomeoneElsesLeave() {
            givenLeave(LeaveStatus.PENDING, TODAY.plusDays(3));
            assertThatThrownBy(() -> service.cancel(99L, 10L)).isInstanceOf(AccessDeniedException.class);
        }

        @Test
        void rejectedLeaveCannotBeCancelled() {
            givenLeave(LeaveStatus.REJECTED, TODAY.plusDays(3));
            assertBusinessError(() -> service.cancel(3L, 10L), "INVALID_STATUS_TRANSITION");
        }
    }

    @Nested
    class Decide {

        @Test
        void directManagerApproves() {
            givenEmployee(manager);
            givenLeave(LeaveStatus.PENDING, TODAY.plusDays(3));

            LeaveResponse result = service.approve(2L, 10L, "Enjoy");

            assertThat(result.status()).isEqualTo(LeaveStatus.APPROVED);
            assertThat(result.approverName()).isEqualTo("Manager");
        }

        @Test
        void otherManagerCannotApprove() {
            givenEmployee(stranger);
            givenLeave(LeaveStatus.PENDING, TODAY.plusDays(3));
            assertThatThrownBy(() -> service.approve(4L, 10L, null)).isInstanceOf(AccessDeniedException.class);
        }

        @Test
        void adminCanApproveAnyone() {
            givenEmployee(ceo);
            givenLeave(LeaveStatus.PENDING, TODAY.plusDays(3));
            assertThat(service.approve(1L, 10L, null).status()).isEqualTo(LeaveStatus.APPROVED);
        }

        @Test
        void rejectRefundsBalance() {
            givenEmployee(manager);
            LeaveRequest leave = givenLeave(LeaveStatus.PENDING, TODAY.plusDays(3));

            LeaveResponse result = service.reject(2L, 10L, "Busy week");

            assertThat(result.status()).isEqualTo(LeaveStatus.REJECTED);
            verify(balanceService).refundForLeave(leave, TransactionType.LEAVE_REJECTED_REFUND, manager);
        }

        @Test
        void rejectRequiresRemarks() {
            givenEmployee(manager);
            givenLeave(LeaveStatus.PENDING, TODAY.plusDays(3));
            assertBusinessError(() -> service.reject(2L, 10L, " "), "REMARKS_REQUIRED");
        }

        @Test
        void approvingCancellationRefundsBalance() {
            givenEmployee(manager);
            LeaveRequest leave = givenLeave(LeaveStatus.CANCELLATION_PENDING, TODAY.plusDays(3));

            assertThat(service.approve(2L, 10L, null).status()).isEqualTo(LeaveStatus.CANCELLED);
            verify(balanceService).refundForLeave(leave, TransactionType.LEAVE_CANCELLED_REFUND, manager);
        }

        @Test
        void rejectingCancellationKeepsLeaveApproved() {
            givenEmployee(manager);
            givenLeave(LeaveStatus.CANCELLATION_PENDING, TODAY.plusDays(3));

            assertThat(service.reject(2L, 10L, "Need you that week").status()).isEqualTo(LeaveStatus.APPROVED);
            verify(balanceService, never()).refundForLeave(any(), any(), any());
        }
    }

    // ---------------------------------------------------------------------------------------------

    private static Employee employee(Long id, String name, Role role, Employee manager) {
        Employee e = new Employee(name, name.toLowerCase().replace(" ", "") + "@x.test",
                name.toLowerCase().replace(" ", ""), "hash", role, null, manager, TODAY.minusYears(1));
        ReflectionTestUtils.setField(e, "id", id);
        return e;
    }

    private void givenEmployee(Employee e) {
        when(employees.findById(e.getId())).thenReturn(Optional.of(e));
    }

    private LeaveRequest givenLeave(LeaveStatus status, LocalDate start) {
        LeaveRequest leave = new LeaveRequest(employee, LeaveType.CASUAL, start, start, false, BigDecimal.ONE, "reason");
        ReflectionTestUtils.setField(leave, "id", 10L);
        ReflectionTestUtils.setField(leave, "status", status);
        when(leaves.findDetailedById(eq(10L))).thenReturn(Optional.of(leave));
        return leave;
    }

    private static ApplyLeaveRequest request(LocalDate start, LocalDate end, boolean halfDay) {
        return new ApplyLeaveRequest(LeaveType.CASUAL, start, end, halfDay, "Personal work");
    }

    private static void assertBusinessError(Runnable action, String code) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getCode())
                .isEqualTo(code);
    }
}
