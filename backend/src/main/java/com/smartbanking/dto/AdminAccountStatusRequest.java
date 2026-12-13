package com.smartbanking.dto;

import com.smartbanking.entity.AccountStatus;
import javax.validation.constraints.NotNull;

public class AdminAccountStatusRequest {
    @NotNull(message = "Account status is required")
    private AccountStatus status;

    public AccountStatus getStatus() { return status; }
    public void setStatus(AccountStatus status) { this.status = status; }
}
