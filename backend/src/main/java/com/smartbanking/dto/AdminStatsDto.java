package com.smartbanking.dto;

import java.math.BigDecimal;
import java.util.Map;

public class AdminStatsDto {
    private long totalCustomers;
    private long totalAccounts;
    private long activeAccounts;
    private long totalTransactions;
    private BigDecimal totalSystemLiquidity;
    private BigDecimal totalDepositVolume;
    private BigDecimal totalWithdrawalVolume;
    private BigDecimal totalTransferVolume;
    private long openComplaints;
    private Map<String, Long> transactionCountsByType;

    public long getTotalCustomers() { return totalCustomers; }
    public void setTotalCustomers(long totalCustomers) { this.totalCustomers = totalCustomers; }

    public long getTotalAccounts() { return totalAccounts; }
    public void setTotalAccounts(long totalAccounts) { this.totalAccounts = totalAccounts; }

    public long getActiveAccounts() { return activeAccounts; }
    public void setActiveAccounts(long activeAccounts) { this.activeAccounts = activeAccounts; }

    public long getTotalTransactions() { return totalTransactions; }
    public void setTotalTransactions(long totalTransactions) { this.totalTransactions = totalTransactions; }

    public BigDecimal getTotalSystemLiquidity() { return totalSystemLiquidity; }
    public void setTotalSystemLiquidity(BigDecimal totalSystemLiquidity) { this.totalSystemLiquidity = totalSystemLiquidity; }

    public BigDecimal getTotalDepositVolume() { return totalDepositVolume; }
    public void setTotalDepositVolume(BigDecimal totalDepositVolume) { this.totalDepositVolume = totalDepositVolume; }

    public BigDecimal getTotalWithdrawalVolume() { return totalWithdrawalVolume; }
    public void setTotalWithdrawalVolume(BigDecimal totalWithdrawalVolume) { this.totalWithdrawalVolume = totalWithdrawalVolume; }

    public BigDecimal getTotalTransferVolume() { return totalTransferVolume; }
    public void setTotalTransferVolume(BigDecimal totalTransferVolume) { this.totalTransferVolume = totalTransferVolume; }

    public long getOpenComplaints() { return openComplaints; }
    public void setOpenComplaints(long openComplaints) { this.openComplaints = openComplaints; }

    public Map<String, Long> getTransactionCountsByType() { return transactionCountsByType; }
    public void setTransactionCountsByType(Map<String, Long> transactionCountsByType) { this.transactionCountsByType = transactionCountsByType; }
}
