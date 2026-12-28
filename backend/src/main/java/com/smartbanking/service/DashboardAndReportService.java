package com.smartbanking.service;

import com.smartbanking.dto.*;
import com.smartbanking.entity.*;
import com.smartbanking.repository.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import javax.annotation.PreDestroy;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

@Service
public class DashboardAndReportService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final IncomeRepository incomeRepository;
    private final ExpenseRepository expenseRepository;
    private final SavingsGoalRepository savingsGoalRepository;
    private final BudgetRepository budgetRepository;
    private final AccountService accountService;
    private final TransactionService transactionService;
    private final BudgetService budgetService;
    private final SavingsGoalService savingsGoalService;
    private final FinanceService financeService;
    private final CurrentUserService currentUserService;
    private final ExecutorService readPool = Executors.newFixedThreadPool(8, r -> {
        Thread t = new Thread(r, "dashboard-read-worker");
        t.setDaemon(true);
        return t;
    });

    public DashboardAndReportService(AccountRepository accountRepository,
                                     TransactionRepository transactionRepository,
                                     IncomeRepository incomeRepository,
                                     ExpenseRepository expenseRepository,
                                     SavingsGoalRepository savingsGoalRepository,
                                     BudgetRepository budgetRepository,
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
        this.budgetRepository = budgetRepository;
        this.accountService = accountService;
        this.transactionService = transactionService;
        this.budgetService = budgetService;
        this.savingsGoalService = savingsGoalService;
        this.financeService = financeService;
        this.currentUserService = currentUserService;
    }

    @PreDestroy
    public void shutdown() {
        readPool.shutdown();
    }

    public DashboardSummaryDto getUserDashboard() {
        Long userId = currentUserService.getCurrentUserId();
        LocalDate now = LocalDate.now();
        YearMonth currentYm = YearMonth.from(now);
        LocalDate trendStart = currentYm.minusMonths(5).atDay(1);
        LocalDate monthEnd = currentYm.atEndOfMonth();

        CompletableFuture<List<AccountDto>> accountsFuture = CompletableFuture.supplyAsync(
                () -> accountRepository.findByUserIdOrderByCreatedAtAsc(userId)
                        .stream().map(accountService::toDto).collect(Collectors.toList()),
                readPool);
        CompletableFuture<List<TransactionDto>> recentTxFuture = CompletableFuture.supplyAsync(
                () -> transactionRepository.findRecentForUser(userId, PageRequest.of(0, 6))
                        .stream().map(transactionService::toDto).collect(Collectors.toList()),
                readPool);
        CompletableFuture<List<SavingsGoalDto>> goalsFuture = CompletableFuture.supplyAsync(
                () -> savingsGoalRepository.findByUserIdOrderByTargetDateAscIdDesc(userId)
                        .stream().map(savingsGoalService::toDto).collect(Collectors.toList()),
                readPool);
        CompletableFuture<List<Income>> incomesFuture = CompletableFuture.supplyAsync(
                () -> incomeRepository.findByUserIdAndIncomeDateBetweenOrderByIncomeDateDescIdDesc(userId, trendStart, monthEnd),
                readPool);
        CompletableFuture<List<Expense>> expensesFuture = CompletableFuture.supplyAsync(
                () -> expenseRepository.findByUserIdAndExpenseDateBetweenOrderByExpenseDateDescIdDesc(userId, trendStart, monthEnd),
                readPool);
        CompletableFuture<List<Budget>> budgetsFuture = CompletableFuture.supplyAsync(
                () -> budgetRepository.findByUserIdAndYearAndMonthOrderByCategoryAsc(userId, now.getYear(), now.getMonthValue()),
                readPool);

        CompletableFuture.allOf(accountsFuture, recentTxFuture, goalsFuture, incomesFuture, expensesFuture, budgetsFuture).join();

        List<AccountDto> accounts = accountsFuture.join();
        List<TransactionDto> recentTx = recentTxFuture.join();
        List<SavingsGoalDto> goals = goalsFuture.join();
        List<Income> sixMonthIncomes = incomesFuture.join();
        List<Expense> sixMonthExpenses = expensesFuture.join();
        List<Budget> monthBudgets = budgetsFuture.join();

        BigDecimal totalBalance = accounts.stream()
                .filter(a -> !"CLOSED".equals(a.getStatus()))
                .map(AccountDto::getBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalGoalsSaved = goals.stream()
                .map(SavingsGoalDto::getSavedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal monthlyIncome = BigDecimal.ZERO;
        for (Income i : sixMonthIncomes) {
            if (i.getIncomeDate() != null && YearMonth.from(i.getIncomeDate()).equals(currentYm)) {
                monthlyIncome = monthlyIncome.add(i.getAmount());
            }
        }

        BigDecimal monthlyExpenses = BigDecimal.ZERO;
        Map<String, BigDecimal> expenseByCat = new LinkedHashMap<String, BigDecimal>();
        List<Expense> currentMonthExpenses = new ArrayList<Expense>();
        for (Expense e : sixMonthExpenses) {
            if (e.getExpenseDate() != null && YearMonth.from(e.getExpenseDate()).equals(currentYm)) {
                monthlyExpenses = monthlyExpenses.add(e.getAmount());
                expenseByCat.merge(e.getCategory(), e.getAmount(), BigDecimal::add);
                currentMonthExpenses.add(e);
            }
        }

        BigDecimal monthlySavings = monthlyIncome.subtract(monthlyExpenses);
        List<BudgetDto> budgets = budgetService.getBudgetsFromLoaded(monthBudgets, currentMonthExpenses);
        List<Map<String, Object>> trend = aggregateMonthlyTrend(sixMonthIncomes, sixMonthExpenses, currentYm, 6);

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

    public ReportResponseDto getReport(LocalDate startDate, LocalDate endDate) {
        Long userId = currentUserService.getCurrentUserId();
        LocalDate end = endDate != null ? endDate : LocalDate.now();
        LocalDate start = startDate != null ? startDate : end.withDayOfMonth(1);
        if (start.isAfter(end)) {
            LocalDate tmp = start;
            start = end;
            end = tmp;
        }
        final LocalDate finalStart = start;
        final LocalDate finalEnd = end;
        YearMonth currentYm = YearMonth.now();
        LocalDate trendStart = currentYm.minusMonths(5).atDay(1);
        LocalDate trendEnd = currentYm.atEndOfMonth();
        LocalDate budgetMonthStart = finalEnd.withDayOfMonth(1);
        LocalDate budgetMonthEnd = budgetMonthStart.withDayOfMonth(budgetMonthStart.lengthOfMonth());

        CompletableFuture<List<Income>> incomesFuture = CompletableFuture.supplyAsync(
                () -> incomeRepository.findByUserIdAndIncomeDateBetweenOrderByIncomeDateDescIdDesc(userId, finalStart, finalEnd),
                readPool);
        CompletableFuture<List<Expense>> expensesFuture = CompletableFuture.supplyAsync(
                () -> expenseRepository.findByUserIdAndExpenseDateBetweenOrderByExpenseDateDescIdDesc(userId, finalStart, finalEnd),
                readPool);
        CompletableFuture<List<TransactionDto>> txFuture = CompletableFuture.supplyAsync(
                () -> transactionService.filterTransactions(
                        transactionRepository.findAllForUser(userId), null, null, finalStart, finalEnd),
                readPool);
        CompletableFuture<List<Income>> trendIncFuture = CompletableFuture.supplyAsync(
                () -> incomeRepository.findByUserIdAndIncomeDateBetweenOrderByIncomeDateDescIdDesc(userId, trendStart, trendEnd),
                readPool);
        CompletableFuture<List<Expense>> trendExpFuture = CompletableFuture.supplyAsync(
                () -> expenseRepository.findByUserIdAndExpenseDateBetweenOrderByExpenseDateDescIdDesc(userId, trendStart, trendEnd),
                readPool);
        CompletableFuture<List<BudgetDto>> budgetsFuture = CompletableFuture.supplyAsync(
                () -> {
                    List<Budget> bs = budgetRepository.findByUserIdAndYearAndMonthOrderByCategoryAsc(
                            userId, finalEnd.getYear(), finalEnd.getMonthValue());
                    if (bs.isEmpty()) return Collections.emptyList();
                    List<Expense> bExp = expenseRepository.findByUserIdAndExpenseDateBetweenOrderByExpenseDateDescIdDesc(
                            userId, budgetMonthStart, budgetMonthEnd);
                    return budgetService.getBudgetsFromLoaded(bs, bExp);
                },
                readPool);
        CompletableFuture<List<SavingsGoalDto>> goalsFuture = CompletableFuture.supplyAsync(
                () -> savingsGoalRepository.findByUserIdOrderByTargetDateAscIdDesc(userId)
                        .stream().map(savingsGoalService::toDto).collect(Collectors.toList()),
                readPool);

        CompletableFuture.allOf(incomesFuture, expensesFuture, txFuture, trendIncFuture, trendExpFuture, budgetsFuture, goalsFuture).join();

        List<Income> incomes = incomesFuture.join();
        List<Expense> expenses = expensesFuture.join();
        List<TransactionDto> txs = txFuture.join();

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
        report.setStartDate(finalStart);
        report.setEndDate(finalEnd);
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
        report.setMonthlyComparison(aggregateMonthlyTrend(trendIncFuture.join(), trendExpFuture.join(), currentYm, 6));
        report.setBudgetUtilization(budgetsFuture.join());
        report.setSavingsGoals(goalsFuture.join());
        report.setTransactions(txs);
        report.setIncomes(incomes.stream().map(financeService::toIncomeDto).collect(Collectors.toList()));
        report.setExpenses(expenses.stream().map(financeService::toExpenseDto).collect(Collectors.toList()));
        return report;
    }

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
        YearMonth current = YearMonth.now();
        LocalDate start = current.minusMonths(monthsBack - 1L).atDay(1);
        LocalDate end = current.atEndOfMonth();
        List<Income> incomes = incomeRepository.findByUserIdAndIncomeDateBetweenOrderByIncomeDateDescIdDesc(userId, start, end);
        List<Expense> expenses = expenseRepository.findByUserIdAndExpenseDateBetweenOrderByExpenseDateDescIdDesc(userId, start, end);
        return aggregateMonthlyTrend(incomes, expenses, current, monthsBack);
    }

    private List<Map<String, Object>> aggregateMonthlyTrend(List<Income> incomes, List<Expense> expenses, YearMonth current, int monthsBack) {
        Map<YearMonth, BigDecimal> incMap = new HashMap<YearMonth, BigDecimal>();
        for (Income i : incomes) {
            if (i.getIncomeDate() != null) {
                incMap.merge(YearMonth.from(i.getIncomeDate()), i.getAmount(), BigDecimal::add);
            }
        }
        Map<YearMonth, BigDecimal> expMap = new HashMap<YearMonth, BigDecimal>();
        for (Expense e : expenses) {
            if (e.getExpenseDate() != null) {
                expMap.merge(YearMonth.from(e.getExpenseDate()), e.getAmount(), BigDecimal::add);
            }
        }

        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>(monthsBack);
        for (int i = monthsBack - 1; i >= 0; i--) {
            YearMonth ym = current.minusMonths(i);
            BigDecimal inc = incMap.getOrDefault(ym, BigDecimal.ZERO);
            BigDecimal exp = expMap.getOrDefault(ym, BigDecimal.ZERO);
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
