package com.smartbanking.controller;

import com.smartbanking.dto.IncomeExpenseDto;
import com.smartbanking.dto.IncomeExpenseRequest;
import com.smartbanking.service.FinanceService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/finance")
public class FinanceController {

    private final FinanceService financeService;

    public FinanceController(FinanceService financeService) {
        this.financeService = financeService;
    }

    @GetMapping("/income")
    public ResponseEntity<List<IncomeExpenseDto>> getIncomes(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(financeService.getIncomes(startDate, endDate));
    }

    @PostMapping("/income")
    public ResponseEntity<IncomeExpenseDto> addIncome(@Valid @RequestBody IncomeExpenseRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(financeService.addIncome(req));
    }

    @PutMapping("/income/{id}")
    public ResponseEntity<IncomeExpenseDto> updateIncome(@PathVariable Long id, @Valid @RequestBody IncomeExpenseRequest req) {
        return ResponseEntity.ok(financeService.updateIncome(id, req));
    }

    @DeleteMapping("/income/{id}")
    public ResponseEntity<Void> deleteIncome(@PathVariable Long id) {
        financeService.deleteIncome(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/expenses")
    public ResponseEntity<List<IncomeExpenseDto>> getExpenses(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(financeService.getExpenses(startDate, endDate));
    }

    @PostMapping("/expenses")
    public ResponseEntity<IncomeExpenseDto> addExpense(@Valid @RequestBody IncomeExpenseRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(financeService.addExpense(req));
    }

    @PutMapping("/expenses/{id}")
    public ResponseEntity<IncomeExpenseDto> updateExpense(@PathVariable Long id, @Valid @RequestBody IncomeExpenseRequest req) {
        return ResponseEntity.ok(financeService.updateExpense(id, req));
    }

    @DeleteMapping("/expenses/{id}")
    public ResponseEntity<Void> deleteExpense(@PathVariable Long id) {
        financeService.deleteExpense(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> getMonthlySummary(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year) {
        LocalDate now = LocalDate.now();
        int m = month != null ? month : now.getMonthValue();
        int y = year != null ? year : now.getYear();
        return ResponseEntity.ok(financeService.getMonthlySummary(m, y));
    }
}
