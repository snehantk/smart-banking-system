package com.smartbanking.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public class ReportResponseDto {
    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal totalIncome;
    private BigDecimal totalExpense;
    private BigDecimal netSavings;
    private double savingsRatePercent;
    private int transactionCount;
    private BigDecimal totalDepositVolume;
    private BigDecimal totalWithdrawalVolume;
    private BigDecimal totalTransferVolume;
    private Map<String, BigDecimal> incomeByCategory;
    private Map<String, BigDecimal> expenseByCategory;
    private List<Map<String, Object>> monthlyComparison;
    private List<BudgetDto> budgetUtilization;
    private List<SavingsGoalDto> savingsGoals;
    private List<TransactionDto> transactions;
    private List<IncomeExpenseDto> incomes;
    private List<IncomeExpenseDto> expenses;

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

    public BigDecimal getTotalIncome() { return totalIncome; }
    public void setTotalIncome(BigDecimal totalIncome) { this.totalIncome = totalIncome; }

    public BigDecimal getTotalExpense() { return totalExpense; }
    public void setTotalExpense(BigDecimal totalExpense) { this.totalExpense = totalExpense; }

    public BigDecimal getNetSavings() { return netSavings; }
    public void setNetSavings(BigDecimal netSavings) { this.netSavings = netSavings; }

    public double getSavingsRatePercent() { return savingsRatePercent; }
    public void setSavingsRatePercent(double savingsRatePercent) { this.savingsRatePercent = savingsRatePercent; }

    public int getTransactionCount() { return transactionCount; }
    public void setTransactionCount(int transactionCount) { this.transactionCount = transactionCount; }

    public BigDecimal getTotalDepositVolume() { return totalDepositVolume; }
    public void setTotalDepositVolume(BigDecimal totalDepositVolume) { this.totalDepositVolume = totalDepositVolume; }

    public BigDecimal getTotalWithdrawalVolume() { return totalWithdrawalVolume; }
    public void setTotalWithdrawalVolume(BigDecimal totalWithdrawalVolume) { this.totalWithdrawalVolume = totalWithdrawalVolume; }

    public BigDecimal getTotalTransferVolume() { return totalTransferVolume; }
    public void setTotalTransferVolume(BigDecimal totalTransferVolume) { this.totalTransferVolume = totalTransferVolume; }

    public Map<String, BigDecimal> getIncomeByCategory() { return incomeByCategory; }
    public void setIncomeByCategory(Map<String, BigDecimal> incomeByCategory) { this.incomeByCategory = incomeByCategory; }

    public Map<String, BigDecimal> getExpenseByCategory() { return expenseByCategory; }
    public void setExpenseByCategory(Map<String, BigDecimal> expenseByCategory) { this.expenseByCategory = expenseByCategory; }

    public List<Map<String, Object>> getMonthlyComparison() { return monthlyComparison; }
    public void setMonthlyComparison(List<Map<String, Object>> monthlyComparison) { this.monthlyComparison = monthlyComparison; }

    public List<BudgetDto> getBudgetUtilization() { return budgetUtilization; }
    public void setBudgetUtilization(List<BudgetDto> budgetUtilization) { this.budgetUtilization = budgetUtilization; }

    public List<SavingsGoalDto> getSavingsGoals() { return savingsGoals; }
    public void setSavingsGoals(List<SavingsGoalDto> savingsGoals) { this.savingsGoals = savingsGoals; }

    public List<TransactionDto> getTransactions() { return transactions; }
    public void setTransactions(List<TransactionDto> transactions) { this.transactions = transactions; }

    public List<IncomeExpenseDto> getIncomes() { return incomes; }
    public void setIncomes(List<IncomeExpenseDto> incomes) { this.incomes = incomes; }

    public List<IncomeExpenseDto> getExpenses() { return expenses; }
    public void setExpenses(List<IncomeExpenseDto> expenses) { this.expenses = expenses; }
}
