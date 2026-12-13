package com.smartbanking.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public class DashboardSummaryDto {
    private BigDecimal totalBalance;
    private BigDecimal monthlyIncome;
    private BigDecimal monthlyExpenses;
    private BigDecimal monthlySavings;
    private BigDecimal totalSavingsGoalSaved;
    private List<AccountDto> accounts;
    private List<TransactionDto> recentTransactions;
    private List<BudgetDto> budgets;
    private List<SavingsGoalDto> savingsGoals;
    private List<Map<String, Object>> monthlyTrend; // [{label, income, expense}]
    private Map<String, BigDecimal> expenseByCategory;

    public BigDecimal getTotalBalance() { return totalBalance; }
    public void setTotalBalance(BigDecimal totalBalance) { this.totalBalance = totalBalance; }

    public BigDecimal getMonthlyIncome() { return monthlyIncome; }
    public void setMonthlyIncome(BigDecimal monthlyIncome) { this.monthlyIncome = monthlyIncome; }

    public BigDecimal getMonthlyExpenses() { return monthlyExpenses; }
    public void setMonthlyExpenses(BigDecimal monthlyExpenses) { this.monthlyExpenses = monthlyExpenses; }

    public BigDecimal getMonthlySavings() { return monthlySavings; }
    public void setMonthlySavings(BigDecimal monthlySavings) { this.monthlySavings = monthlySavings; }

    public BigDecimal getTotalSavingsGoalSaved() { return totalSavingsGoalSaved; }
    public void setTotalSavingsGoalSaved(BigDecimal totalSavingsGoalSaved) { this.totalSavingsGoalSaved = totalSavingsGoalSaved; }

    public List<AccountDto> getAccounts() { return accounts; }
    public void setAccounts(List<AccountDto> accounts) { this.accounts = accounts; }

    public List<TransactionDto> getRecentTransactions() { return recentTransactions; }
    public void setRecentTransactions(List<TransactionDto> recentTransactions) { this.recentTransactions = recentTransactions; }

    public List<BudgetDto> getBudgets() { return budgets; }
    public void setBudgets(List<BudgetDto> budgets) { this.budgets = budgets; }

    public List<SavingsGoalDto> getSavingsGoals() { return savingsGoals; }
    public void setSavingsGoals(List<SavingsGoalDto> savingsGoals) { this.savingsGoals = savingsGoals; }

    public List<Map<String, Object>> getMonthlyTrend() { return monthlyTrend; }
    public void setMonthlyTrend(List<Map<String, Object>> monthlyTrend) { this.monthlyTrend = monthlyTrend; }

    public Map<String, BigDecimal> getExpenseByCategory() { return expenseByCategory; }
    public void setExpenseByCategory(Map<String, BigDecimal> expenseByCategory) { this.expenseByCategory = expenseByCategory; }
}
