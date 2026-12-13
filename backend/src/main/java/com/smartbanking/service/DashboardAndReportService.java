package com.smartbanking.service;

import com.smartbanking.dto.*;
import com.smartbanking.entity.*;
import com.smartbanking.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DashboardAndReportService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final IncomeRepository incomeRepository;
    private final ExpenseRepository expenseRepository;
    private final SavingsGoalRepository savingsGoalRepository;
    private final AccountService accountService;
    private final TransactionService transactionService;
    private final BudgetService budgetService;
    private final SavingsGoalService savingsGoalService;
    private final FinanceService financeService;
    private final CurrentUserService currentUserService;

    public DashboardAndReportService(AccountRepository accountRepository,
                                     TransactionRepository transactionRepository,
                                     IncomeRepository incomeRepository,
                                     ExpenseRepository expenseRepository,
                                     SavingsGoalRepository savingsGoalRepository,
                                     AccountService accountService,
                                     TransactionService transactionService,
                                     BudgetService budgetService,
                                     SavingsGoalService savingsGoalService,
                                     FinanceService financeService,
                                     CurrentUserService currentUserService) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.incomeRepository = incomeRepository;
        this.expenseRepository = expenseRepository;
        this.savingsGoalRepository = savingsGoalRepository;
        this.accountService = accountService;
        this.transactionService = transactionService;
        this.budgetService = budgetService;
        this.savingsGoalService = savingsGoalService;
        this.financeService = financeService;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryDto getUserDashboard() {
        User user = currentUserService.getCurrentUser();
        LocalDate now = LocalDate.now();
        LocalDate monthStart = now.withDayOfMonth(1);
        LocalDate monthEnd = now.withDayOfMonth(now.lengthOfMonth());

        BigDecimal totalBalance = safeDecimal(accountRepository.sumActiveBalanceByUserId(user.getId()));
        BigDecimal monthlyIncome = safeDecimal(incomeRepository.sumByUserIdAndDateBetween(user.getId(), monthStart, monthEnd));
        BigDecimal monthlyExpenses = safeDecimal(expenseRepository.sumByUserIdAndDateBetween(user.getId(), monthStart, monthEnd));
        BigDecimal monthlySavings = monthlyIncome.subtract(monthlyExpenses);
        BigDecimal totalGoalsSaved = safeDecimal(savingsGoalRepository.sumSavedByUserId(user.getId()));

        List<AccountDto> accounts = accountService.getMyAccounts();
        List<TransactionDto> recentTx = transactionRepository.findAllForUser(user.getId())
                .stream().limit(6).map(transactionService::toDto).collect(Collectors.toList());
        List<BudgetDto> budgets = budgetService.getBudgets(now.getMonthValue(), now.getYear());
        List<SavingsGoalDto> goals = savingsGoalService.getMyGoals();

        List<Expense> monthExpenseRows = expenseRepository.findByUserIdAndExpenseDateBetweenOrderByExpenseDateDescIdDesc(
                user.getId(), monthStart, monthEnd);
        Map<String, BigDecimal> expenseByCat = new LinkedHashMap<String, BigDecimal>();
        for (Expense e : monthExpenseRows) {
            expenseByCat.merge(e.getCategory(), e.getAmount(), BigDecimal::add);
        }

        List<Map<String, Object>> trend = buildMonthlyTrend(user.getId(), 6);

        DashboardSummaryDto dto = new DashboardSummaryDto();
        dto.setTotalBalance(totalBalance);
        dto.setMonthlyIncome(monthlyIncome);
        dto.setMonthlyExpenses(monthlyExpenses);
        dto.setMonthlySavings(monthlySavings);
        dto.setTotalSavingsGoalSaved(totalGoalsSaved);
        dto.setAccounts(accounts);
        dto.setRecentTransactions(recentTx);
        dto.setBudgets(budgets);
        dto.setSavingsGoals(goals);
        dto.setMonthlyTrend(trend);
        dto.setExpenseByCategory(expenseByCat);
        return dto;
    }

    @Transactional(readOnly = true)
    public ReportResponseDto getReport(LocalDate startDate, LocalDate endDate) {
        User user = currentUserService.getCurrentUser();
        LocalDate end = endDate != null ? endDate : LocalDate.now();
        LocalDate start = startDate != null ? startDate : end.withDayOfMonth(1);
        if (start.isAfter(end)) {
            LocalDate tmp = start;
            start = end;
            end = tmp;
        }

        List<Income> incomes = incomeRepository.findByUserIdAndIncomeDateBetweenOrderByIncomeDateDescIdDesc(user.getId(), start, end);
        List<Expense> expenses = expenseRepository.findByUserIdAndExpenseDateBetweenOrderByExpenseDateDescIdDesc(user.getId(), start, end);
        List<TransactionDto> txs = transactionService.filterTransactions(
                transactionRepository.findAllForUser(user.getId()), null, null, start, end);

        BigDecimal totalIncome = incomes.stream().map(Income::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalExpense = expenses.stream().map(Expense::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal netSavings = totalIncome.subtract(totalExpense);
        double savingsRate = totalIncome.compareTo(BigDecimal.ZERO) > 0
                ? netSavings.multiply(BigDecimal.valueOf(100))
                        .divide(totalIncome, 2, RoundingMode.HALF_UP)
                        .doubleValue()
                : 0.0;

        Map<String, BigDecimal> incomeByCat = new LinkedHashMap<String, BigDecimal>();
        for (Income i : incomes) {
            incomeByCat.merge(i.getCategory(), i.getAmount(), BigDecimal::add);
        }

        Map<String, BigDecimal> expenseByCat = new LinkedHashMap<String, BigDecimal>();
        for (Expense e : expenses) {
            expenseByCat.merge(e.getCategory(), e.getAmount(), BigDecimal::add);
        }

        BigDecimal depositVol = BigDecimal.ZERO;
        BigDecimal withdrawVol = BigDecimal.ZERO;
        BigDecimal transferVol = BigDecimal.ZERO;
        for (TransactionDto t : txs) {
            if ("DEPOSIT".equals(t.getTransactionType())) depositVol = depositVol.add(t.getAmount());
            else if ("WITHDRAWAL".equals(t.getTransactionType())) withdrawVol = withdrawVol.add(t.getAmount());
            else if ("TRANSFER".equals(t.getTransactionType())) transferVol = transferVol.add(t.getAmount());
        }

        ReportResponseDto report = new ReportResponseDto();
        report.setStartDate(start);
        report.setEndDate(end);
        report.setTotalIncome(totalIncome);
        report.setTotalExpense(totalExpense);
        report.setNetSavings(netSavings);
        report.setSavingsRatePercent(savingsRate);
        report.setTransactionCount(txs.size());
        report.setTotalDepositVolume(depositVol);
        report.setTotalWithdrawalVolume(withdrawVol);
        report.setTotalTransferVolume(transferVol);
        report.setIncomeByCategory(incomeByCat);
        report.setExpenseByCategory(expenseByCat);
        report.setMonthlyComparison(buildMonthlyTrend(user.getId(), 6));
        report.setBudgetUtilization(budgetService.getBudgets(end.getMonthValue(), end.getYear()));
        report.setSavingsGoals(savingsGoalService.getMyGoals());
        report.setTransactions(txs);
        report.setIncomes(incomes.stream().map(financeService::toIncomeDto).collect(Collectors.toList()));
        report.setExpenses(expenses.stream().map(financeService::toExpenseDto).collect(Collectors.toList()));
        return report;
    }

    @Transactional(readOnly = true)
    public String exportReportCsv(LocalDate startDate, LocalDate endDate) {
        ReportResponseDto r = getReport(startDate, endDate);
        StringBuilder sb = new StringBuilder();
        sb.append("SMART BANKING & FINANCIAL MANAGEMENT SYSTEM - FINANCIAL REPORT\n");
        sb.append("Period,").append(r.getStartDate()).append(" to ").append(r.getEndDate()).append("\n");
        sb.append("Total Income,").append(r.getTotalIncome()).append("\n");
        sb.append("Total Expense,").append(r.getTotalExpense()).append("\n");
        sb.append("Net Savings,").append(r.getNetSavings()).append("\n");
        sb.append("Savings Rate (%),").append(r.getSavingsRatePercent()).append("\n\n");

        sb.append("BANK TRANSACTIONS\n");
        sb.append("Ref,Type,Sender,Receiver,Amount,Status,Date,Description\n");
        for (TransactionDto t : r.getTransactions()) {
            sb.append(csv(t.getTransactionRef())).append(',')
              .append(csv(t.getTransactionType())).append(',')
              .append(csv(t.getSenderAccountNumber())).append(',')
              .append(csv(t.getReceiverAccountNumber())).append(',')
              .append(t.getAmount()).append(',')
              .append(csv(t.getStatus())).append(',')
              .append(csv(String.valueOf(t.getTransactionDate()))).append(',')
              .append(csv(t.getDescription())).append('\n');
        }

        sb.append("\nINCOME RECORDS\n");
        sb.append("ID,Category,Amount,Date,Description\n");
        for (IncomeExpenseDto i : r.getIncomes()) {
            sb.append(i.getId()).append(',')
              .append(csv(i.getCategory())).append(',')
              .append(i.getAmount()).append(',')
              .append(i.getRecordDate()).append(',')
              .append(csv(i.getDescription())).append('\n');
        }

        sb.append("\nEXPENSE RECORDS\n");
        sb.append("ID,Category,Amount,Date,Description\n");
        for (IncomeExpenseDto e : r.getExpenses()) {
            sb.append(e.getId()).append(',')
              .append(csv(e.getCategory())).append(',')
              .append(e.getAmount()).append(',')
              .append(e.getRecordDate()).append(',')
              .append(csv(e.getDescription())).append('\n');
        }
        return sb.toString();
    }

    private List<Map<String, Object>> buildMonthlyTrend(Long userId, int monthsBack) {
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        YearMonth current = YearMonth.now();
        for (int i = monthsBack - 1; i >= 0; i--) {
            YearMonth ym = current.minusMonths(i);
            LocalDate s = ym.atDay(1);
            LocalDate e = ym.atEndOfMonth();
            BigDecimal inc = safeDecimal(incomeRepository.sumByUserIdAndDateBetween(userId, s, e));
            BigDecimal exp = safeDecimal(expenseRepository.sumByUserIdAndDateBetween(userId, s, e));
            Map<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("label", ym.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + ym.getYear());
            item.put("income", inc);
            item.put("expense", exp);
            item.put("savings", inc.subtract(exp));
            list.add(item);
        }
        return list;
    }

    private BigDecimal safeDecimal(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    private String csv(String val) {
        if (val == null) return "";
        String escaped = val.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }
}
