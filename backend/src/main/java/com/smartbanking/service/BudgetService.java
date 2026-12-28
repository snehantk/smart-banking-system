package com.smartbanking.service;

import com.smartbanking.dto.BudgetDto;
import com.smartbanking.dto.BudgetRequest;
import com.smartbanking.entity.Budget;
import com.smartbanking.entity.Expense;
import com.smartbanking.entity.User;
import com.smartbanking.exception.ConflictException;
import com.smartbanking.exception.ResourceNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import com.smartbanking.repository.BudgetRepository;
import com.smartbanking.repository.ExpenseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final ExpenseRepository expenseRepository;
    private final CurrentUserService currentUserService;
    private final ActivityLogService activityLogService;

    public BudgetService(BudgetRepository budgetRepository,
                         ExpenseRepository expenseRepository,
                         CurrentUserService currentUserService,
                         ActivityLogService activityLogService) {
        this.budgetRepository = budgetRepository;
        this.expenseRepository = expenseRepository;
        this.currentUserService = currentUserService;
        this.activityLogService = activityLogService;
    }

    public List<BudgetDto> getBudgets(Integer month, Integer year) {
        Long userId = currentUserService.getCurrentUserId();
        if (month != null && year != null) {
            LocalDate start = LocalDate.of(year, month, 1);
            LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
            java.util.concurrent.CompletableFuture<List<Expense>> expFuture = java.util.concurrent.CompletableFuture
                    .supplyAsync(() -> expenseRepository.findByUserIdAndExpenseDateBetweenOrderByExpenseDateDescIdDesc(
                            userId, start, end));
            List<Budget> budgets = budgetRepository.findByUserIdAndYearAndMonthOrderByCategoryAsc(userId, year, month);
            return getBudgetsFromLoaded(budgets, expFuture.join());
        }
        List<Budget> budgets = budgetRepository.findByUserIdOrderByYearDescMonthDescCategoryAsc(userId);
        return budgets.stream().map(b -> toDto(b, userId)).collect(Collectors.toList());
    }

    public List<BudgetDto> getBudgetsForPeriodWithExpenses(Long userId, int month, int year, List<Expense> monthExpenses) {
        List<Budget> budgets = budgetRepository.findByUserIdAndYearAndMonthOrderByCategoryAsc(userId, year, month);
        return getBudgetsFromLoaded(budgets, monthExpenses);
    }

    public List<BudgetDto> getBudgetsFromLoaded(List<Budget> budgets, List<Expense> monthExpenses) {
        if (budgets == null || budgets.isEmpty()) {
            return java.util.Collections.emptyList();
        }
        Map<String, BigDecimal> spentByCat = new HashMap<String, BigDecimal>();
        if (monthExpenses != null) {
            for (Expense e : monthExpenses) {
                if (e.getCategory() != null && e.getAmount() != null) {
                    spentByCat.merge(e.getCategory().toLowerCase(), e.getAmount(), BigDecimal::add);
                }
            }
        }
        return budgets.stream()
                .map(b -> buildBudgetDto(b, spentByCat.getOrDefault(b.getCategory().toLowerCase(), BigDecimal.ZERO)))
                .collect(Collectors.toList());
    }

    @Transactional
    public BudgetDto createBudget(BudgetRequest req) {
        User user = currentUserService.getCurrentUser();
        String category = req.getCategory().trim();
        Optional<Budget> duplicate = budgetRepository.findByUserIdAndCategoryIgnoreCaseAndMonthAndYear(
                user.getId(), category, req.getMonth(), req.getYear());
        if (duplicate.isPresent()) {
            throw new ConflictException("A budget for '" + category + "' in " + req.getMonth() + "/" + req.getYear() + " already exists.");
        }

        Budget budget = new Budget();
        budget.setUser(user);
        budget.setCategory(category);
        budget.setBudgetAmount(req.getBudgetAmount());
        budget.setMonth(req.getMonth());
        budget.setYear(req.getYear());
        Budget saved = budgetRepository.save(budget);

        activityLogService.log(user, "Created monthly budget for " + category + " (" + req.getMonth() + "/" + req.getYear() + ")");
        return toDto(saved, user.getId());
    }

    @Transactional
    public BudgetDto updateBudget(Long id, BudgetRequest req) {
        User user = currentUserService.getCurrentUser();
        Budget budget = budgetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Budget not found."));
        if (!budget.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("You cannot edit this budget.");
        }

        String category = req.getCategory().trim();
        Optional<Budget> conflict = budgetRepository.findByUserIdAndCategoryIgnoreCaseAndMonthAndYear(
                user.getId(), category, req.getMonth(), req.getYear());
        if (conflict.isPresent() && !conflict.get().getId().equals(id)) {
            throw new ConflictException("Another budget already exists for that category and month.");
        }

        budget.setCategory(category);
        budget.setBudgetAmount(req.getBudgetAmount());
        budget.setMonth(req.getMonth());
        budget.setYear(req.getYear());
        return toDto(budgetRepository.save(budget), user.getId());
    }

    @Transactional
    public void deleteBudget(Long id) {
        User user = currentUserService.getCurrentUser();
        Budget budget = budgetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Budget not found."));
        if (!budget.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("You cannot delete this budget.");
        }
        budgetRepository.delete(budget);
        activityLogService.log(user, "Deleted budget #" + id);
    }

    public BudgetDto toDto(Budget b, Long userId) {
        LocalDate start = LocalDate.of(b.getYear(), b.getMonth(), 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
        BigDecimal spent = expenseRepository.sumByUserIdAndCategoryAndDateBetween(userId, b.getCategory(), start, end);
        if (spent == null) {
            spent = BigDecimal.ZERO;
        }
        return buildBudgetDto(b, spent);
    }

    private BudgetDto buildBudgetDto(Budget b, BigDecimal spent) {
        BigDecimal remaining = b.getBudgetAmount().subtract(spent);
        double pct = b.getBudgetAmount().compareTo(BigDecimal.ZERO) > 0
                ? spent.multiply(BigDecimal.valueOf(100))
                        .divide(b.getBudgetAmount(), 2, RoundingMode.HALF_UP)
                        .doubleValue()
                : 0.0;

        String alertStatus = pct >= 100.0 ? "EXCEEDED" : (pct >= 75.0 ? "WARNING" : "SAFE");

        BudgetDto dto = new BudgetDto();
        dto.setId(b.getId());
        dto.setCategory(b.getCategory());
        dto.setBudgetAmount(b.getBudgetAmount());
        dto.setSpentAmount(spent);
        dto.setRemainingAmount(remaining);
        dto.setUtilizationPercent(pct);
        dto.setAlertStatus(alertStatus);
        dto.setMonth(b.getMonth());
        dto.setYear(b.getYear());
        return dto;
    }
}
