package com.lms.balance;

import com.lms.leave.LeaveType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LeaveBalanceRepository extends JpaRepository<LeaveBalance, Long> {

    Optional<LeaveBalance> findByEmployeeIdAndLeaveType(Long employeeId, LeaveType leaveType);

    List<LeaveBalance> findByEmployeeId(Long employeeId);

    /** Balances of many employees in ONE query (instead of one query per employee = N+1). */
    List<LeaveBalance> findByEmployeeIdIn(Collection<Long> employeeIds);

    @EntityGraph(attributePaths = "employee")
    @Query("select b from LeaveBalance b where b.employee.active = true and b.leaveType in :types")
    List<LeaveBalance> findActiveEmployeeBalances(@Param("types") Collection<LeaveType> types);
}
