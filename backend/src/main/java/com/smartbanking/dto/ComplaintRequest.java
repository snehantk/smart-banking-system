package com.smartbanking.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class ComplaintRequest {
    @NotBlank(message = "Subject is required")
    @Size(max = 160, message = "Subject cannot exceed 160 characters")
    private String subject;

    @NotBlank(message = "Description is required")
    @Size(max = 2000, message = "Description cannot exceed 2000 characters")
    private String description;

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
