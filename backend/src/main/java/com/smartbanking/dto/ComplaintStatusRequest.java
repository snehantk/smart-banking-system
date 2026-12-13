package com.smartbanking.dto;

import com.smartbanking.entity.ComplaintStatus;
import javax.validation.constraints.NotNull;

public class ComplaintStatusRequest {
    @NotNull(message = "Complaint status is required")
    private ComplaintStatus status;

    public ComplaintStatus getStatus() { return status; }
    public void setStatus(ComplaintStatus status) { this.status = status; }
}
