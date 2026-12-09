package com.lms.employee;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    Optional<Employee> findByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    /** Direct reports. {@code @EntityGraph} fetches the manager in the same query (avoids N+1). */
    @EntityGraph(attributePaths = "manager")
    List<Employee> findByManagerIdOrderByFullName(Long managerId);

    long countByManagerId(Long managerId);

    record ReportCount(Long managerId, Long count) {
    }

    /** Number of direct reports for many managers in one GROUP BY query. */
    @Query("""
            select new com.lms.employee.EmployeeRepository$ReportCount(e.manager.id, count(e))
            from Employee e where e.manager.id in :managerIds group by e.manager.id
            """)
    List<ReportCount> countReportsByManager(@Param("managerIds") Collection<Long> managerIds);

    @EntityGraph(attributePaths = "manager")
    @Query("select e from Employee e")
    List<Employee> findAllWithManager();

    @EntityGraph(attributePaths = "manager")
    @Query("""
            select e from Employee e
            where (:q = ''
                   or lower(e.fullName) like lower(concat('%', :q, '%'))
                   or lower(e.username) like lower(concat('%', :q, '%'))
                   or lower(e.email) like lower(concat('%', :q, '%')))
            """)
    Page<Employee> search(@Param("q") String query, Pageable pageable);

    List<Employee> findByActiveTrue();
}
