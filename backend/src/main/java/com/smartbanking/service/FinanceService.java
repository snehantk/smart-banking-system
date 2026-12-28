package com.smartbanking.service;

import com.smartbanking.dto.IncomeExpenseDto;
import com.smartbanking.dto.IncomeExpenseRequest;
import com.smartbanking.entity.Expense;
import com.smartbanking.entity.Income;
import com.smartbanking.entity.User;
import com.smartbanking.exception.ResourceNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import com.smartbanking.repository.ExpenseRepository;
import com.smartbanking.repository.IncomeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class FinanceService {

    private final IncomeRepository incomeRepository;
    private final ExpenseRepository expenseRepository;
    private final CurrentUserService currentUserService;
    private final ActivityLogService activityLogService;

    public FinanceService(IncomeRepository incomeRepository,
                          ExpenseRepository expenseRepository,
                          CurrentUserService currentUserService,
                          ActivityLogService activityLogService) {
        this.incomeRepository = incomeRepository;
        this.expenseRepository = expenseRepository;
        this.currentUserService = currentUserService;
        this.activityLogService = activityLogService;
    }

    public List<IncomeExpenseDto> getIncomes(LocalDate startDate, LocalDate endDate) {
        Long userId = currentUserService.getCurrentUserId();
        List<Income> list = (startDate != null && endDate != null)
                ? incomeRepository.findByUserIdAndIncomeDateBetweenOrderByIncomeDateDescIdDesc(userId, startDate, endDate)
                : incomeRepository.findByUserIdOrderByIncomeDateDescIdDesc(userId);
        return list.stream().map(this::toIncomeDto).collect(Collectors.toList());
    }

    @Transactional
    public IncomeExpenseDto addIncome(IncomeExpenseRequest req) {
        User user = currentUserService.getCurrentUser();
        Income inc = new Income();
        inc.setUser(user);
        inc.setCategory(req.getCategory().trim());
        inc.setAmount(req.getAmount());
        inc.setDescription(req.getDescription() != null ? req.getDescription().trim() : null);
        inc.setIncomeDate(req.getRecordDate());
        Income saved = incomeRepository.save(inc);
        activityLogService.log(user, "Added income record (" + saved.getCategory() + ": " + saved.getAmount() + ")");
        return toIncomeDto(saved);
    }

    @Transactional
    public IncomeExpenseDto updateIncome(Long id, IncomeExpenseRequest req) {
        User user = currentUserService.getCurrentUser();
        Income inc = incomeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Income record not found."));
        if (!inc.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("You cannot edit this income record.");
        }
        inc.setCategory(req.getCategory().trim());
        inc.setAmount(req.getAmount());
        inc.setDescription(req.getDescription() != null ? req.getDescription().trim() : null);
        inc.setIncomeDate(req.getRecordDate());
        return toIncomeDto(incomeRepository.save(inc));
    }

    @Transactional
    public void deleteIncome(Long id) {
        User user = currentUserService.getCurrentUser();
        Income inc = incomeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Income record not found."));
        if (!inc.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("You cannot delete this income record.");
        }
        incomeRepository.delete(inc);
        activityLogService.log(user, "Deleted income record #" + id);
    }

    public List<IncomeExpenseDto> getExpenses(LocalDate startDate, LocalDate endDate) {
        Long userId = currentUserService.getCurrentUserId();
        List<Expense> list = (startDate != null && endDate != null)
                ? expenseRepository.findByUserIdAndExpenseDateBetweenOrderByExpenseDateDescIdDesc(userId, startDate, endDate)
                : expenseRepository.findByUserIdOrderByExpenseDateDescIdDesc(userId);
        return list.stream().map(this::toExpenseDto).collect(Collectors.toList());
    }

    @Transactional
    public IncomeExpenseDto addExpense(IncomeExpenseRequest req) {
        User user = currentUserService.getCurrentUser();
        Expense exp = new Expense();
        exp.setUser(user);
        exp.setCategory(req.getCategory().trim());
        exp.setAmount(req.getAmount());
        exp.setDescription(req.getDescription() != null ? req.getDescription().trim() : null);
        exp.setExpenseDate(req.getRecordDate());
        Expense saved = expenseRepository.save(exp);
        activityLogService.log(user, "Added expense record (" + saved.getCategory() + ": " + saved.getAmount() + ")");
        return toExpenseDto(saved);
    }

    @Transactional
    public IncomeExpenseDto updateExpense(Long id, IncomeExpenseRequest req) {
        User user = currentUserService.getCurrentUser();
        Expense exp = expenseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Expense record not found."));
        if (!exp.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("You cannot edit this expense record.");
        }
        exp.setCategory(req.getCategory().trim());
        exp.setAmount(req.getAmount());
        exp.setDescription(req.getDescription() != null ? req.getDescription().trim() : null);
        exp.setExpenseDate(req.getRecordDate());
        return toExpenseDto(expenseRepository.save(exp));
    }

    @Transactional
    public void deleteExpense(Long id) {
        User user = currentUserService.getCurrentUser();
        Expense exp = expenseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Expense record not found."));
        if (!exp.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("You cannot delete this expense record.");
        }
        expenseRepository.delete(exp);
        activityLogService.log(user, "Deleted expense record #" + id);
    }

    public Map<String, Object> getMonthlySummary(int month, int year) {
        Long userId = currentUserService.getCurrentUserId();
        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());

        java.util.concurrent.CompletableFuture<List<Income>> incomesFuture = java.util.concurrent.CompletableFuture
                .supplyAsync(() -> incomeRepository.findByUserIdAndIncomeDateBetweenOrderByIncomeDateDescIdDesc(userId, start, end));
        List<Expense> expenses = expenseRepository.findByUserIdAndExpenseDateBetweenOrderByExpenseDateDescIdDesc(userId, start, end);
        List<Income> incomes = incomesFuture.join();

        BigDecimal totalIncome = incomes.stream().map(Income::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalExpense = expenses.stream().map(Expense::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, BigDecimal> incomeByCategory = new LinkedHashMap<String, BigDecimal>();
        for (Income i : incomes) {
            incomeByCategory.merge(i.getCategory(), i.getAmount(), BigDecimal::add);
        }

        Map<String, BigDecimal> expenseByCategory = new LinkedHashMap<String, BigDecimal>();
        for (Expense e : expenses) {
            expenseByCategory.merge(e.getCategory(), e.getAmount(), BigDecimal::add);
        }

        Map<String, Object> summary = new LinkedHashMap<String, Object>();
        summary.put("month", month);
        summary.put("year", year);
        summary.put("totalIncome", totalIncome);
        summary.put("totalExpense", totalExpense);
        summary.put("netSavings", totalIncome.subtract(totalExpense));
        summary.put("incomeByCategory", incomeByCategory);
        summary.put("expenseByCategory", expenseByCategory);
        return summary;
    }

    public IncomeExpenseDto toIncomeDto(Income i) {
        IncomeExpenseDto dto = new IncomeExpenseDto();
        dto.setId(i.getId());
        dto.setType("INCOME");
        dto.setCategory(i.getCategory());
        dto.setAmount(i.getAmount());
        dto.setDescription(i.getDescription());
        dto.setRecordDate(i.getIncomeDate());
        return dto;
    }

    public IncomeExpenseDto toExpenseDto(Expense e) {
        IncomeExpenseDto dto = new IncomeExpenseDto();
        dto.setId(e.getId());
        dto.setType("EXPENSE");
        dto.setCategory(e.getCategory());
        dto.setAmount(e.getAmount());
        dto.setDescription(e.getDescription());
        dto.setRecordDate(e.getExpenseDate());
        return dto;
    }
}
