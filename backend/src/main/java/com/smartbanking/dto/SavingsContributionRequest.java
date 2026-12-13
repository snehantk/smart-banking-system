package com.smartbanking.dto;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

public class SavingsContributionRequest {
    @NotNull(message = "Contribution amount is required")
    @DecimalMin(value = "1.00", message = "Contribution must be at least 1.00")
    private BigDecimal amount;

    // Optional: if provided, deducts contribution from this bank account atomically
    private Long sourceAccountId;

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public Long getSourceAccountId() { return sourceAccountId; }
    public void setSourceAccountId(Long sourceAccountId) { this.sourceAccountId = sourceAccountId; }
}
