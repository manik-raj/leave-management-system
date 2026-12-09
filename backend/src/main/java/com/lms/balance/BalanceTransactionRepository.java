package com.lms.balance;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BalanceTransactionRepository extends JpaRepository<BalanceTransaction, Long> {

    @EntityGraph(attributePaths = "performedBy")
    Page<BalanceTransaction> findByEmployeeId(Long employeeId, Pageable pageable);
}
