package com.smartbanking.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class IncomeExpenseDto {
    private Long id;
    private String type; // INCOME or EXPENSE
    private String category;
    private BigDecimal amount;
    private String description;
    private LocalDate recordDate;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDate getRecordDate() { return recordDate; }
    public void setRecordDate(LocalDate recordDate) { this.recordDate = recordDate; }
}
