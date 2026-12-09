package com.lms.leave;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    /** Loads the leave together with employee + manager in one query (used before approve/reject). */
    @EntityGraph(attributePaths = {"employee", "employee.manager", "approver"})
    @Query("select l from LeaveRequest l where l.id = :id")
    Optional<LeaveRequest> findDetailedById(@Param("id") Long id);

    /** Two ranges overlap when startA <= endB and endA >= startB. */
    @Query("""
            select count(l) > 0 from LeaveRequest l
            where l.employee.id = :employeeId and l.status in :statuses
              and l.startDate <= :end and l.endDate >= :start
            """)
    boolean existsOverlapping(@Param("employeeId") Long employeeId,
                              @Param("start") LocalDate start,
                              @Param("end") LocalDate end,
                              @Param("statuses") Collection<LeaveStatus> statuses);

    @EntityGraph(attributePaths = {"employee", "approver"})
    Page<LeaveRequest> findByEmployeeIdAndStatusIn(Long employeeId, Collection<LeaveStatus> statuses, Pageable pageable);

    @EntityGraph(attributePaths = {"employee", "approver"})
    @Query(value = """
            select l from LeaveRequest l
            where l.employee.manager.id = :managerId and l.status in :statuses
            """,
            countQuery = """
            select count(l) from LeaveRequest l
            where l.employee.manager.id = :managerId and l.status in :statuses
            """)
    Page<LeaveRequest> findTeamLeaves(@Param("managerId") Long managerId,
                                      @Param("statuses") Collection<LeaveStatus> statuses,
                                      Pageable pageable);

    @EntityGraph(attributePaths = {"employee", "approver"})
    @Query("""
            select l from LeaveRequest l
            where l.employee.manager.id = :managerId and l.status in :statuses
              and l.startDate <= :to and l.endDate >= :from
            order by l.startDate
            """)
    List<LeaveRequest> findTeamLeavesInRange(@Param("managerId") Long managerId,
                                             @Param("statuses") Collection<LeaveStatus> statuses,
                                             @Param("from") LocalDate from,
                                             @Param("to") LocalDate to);

    @EntityGraph(attributePaths = {"employee", "approver"})
    @Query("""
            select l from LeaveRequest l
            where l.employee.id = :employeeId and l.status in :statuses
              and l.startDate <= :to and l.endDate >= :from
            order by l.startDate
            """)
    List<LeaveRequest> findEmployeeLeavesInRange(@Param("employeeId") Long employeeId,
                                                 @Param("statuses") Collection<LeaveStatus> statuses,
                                                 @Param("from") LocalDate from,
                                                 @Param("to") LocalDate to);

    long countByEmployeeManagerIdAndStatusIn(Long managerId, Collection<LeaveStatus> statuses);

    long countByEmployeeIdAndStatusIn(Long employeeId, Collection<LeaveStatus> statuses);
}
