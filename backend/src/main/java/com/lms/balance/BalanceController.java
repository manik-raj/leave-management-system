package com.lms.balance;

import com.lms.balance.dto.BalanceDtos.BalanceResponse;
import com.lms.balance.dto.BalanceDtos.GrantBalanceRequest;
import com.lms.balance.dto.BalanceDtos.TransactionResponse;
import com.lms.common.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static com.lms.security.SecurityUtils.currentUserId;

@Tag(name = "Balances")
@RestController
@RequestMapping("/api/balances")
public class BalanceController {

    private final BalanceService balanceService;

    public BalanceController(BalanceService balanceService) {
        this.balanceService = balanceService;
    }

    @GetMapping("/me")
    public List<BalanceResponse> myBalances() {
        return balanceService.balancesOf(currentUserId());
    }

    @Operation(summary = "My balance ledger (every credit/debit)")
    @GetMapping("/me/transactions")
    public PageResponse<TransactionResponse> myTransactions(
            @PageableDefault(size = 15, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return balanceService.transactionsOf(currentUserId(), pageable);
    }

    @Operation(summary = "Add leave days to a direct report's balance")
    @PostMapping("/grant")
    @PreAuthorize("hasRole('MANAGER')")
    public BalanceResponse grant(@Valid @RequestBody GrantBalanceRequest request) {
        return balanceService.grant(currentUserId(), request);
    }

    @GetMapping("/{employeeId}/transactions")
    @PreAuthorize("hasRole('MANAGER')")
    public PageResponse<TransactionResponse> employeeTransactions(
            @PathVariable Long employeeId,
            @PageableDefault(size = 15, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return balanceService.transactionsOf(currentUserId(), employeeId, pageable);
    }
}
