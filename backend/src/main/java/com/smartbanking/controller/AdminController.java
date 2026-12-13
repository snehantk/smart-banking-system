package com.smartbanking.controller;

import com.smartbanking.dto.*;
import com.smartbanking.service.AdminService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/stats")
    public ResponseEntity<AdminStatsDto> getStats() {
        return ResponseEntity.ok(adminService.getSystemStats());
    }

    @GetMapping("/customers")
    public ResponseEntity<List<UserSummaryDto>> getCustomers() {
        return ResponseEntity.ok(adminService.getAllCustomers());
    }

    @PutMapping("/customers/{id}")
    public ResponseEntity<UserSummaryDto> updateCustomer(@PathVariable Long id,
                                                         @Valid @RequestBody AdminUserUpdateRequest req) {
        return ResponseEntity.ok(adminService.updateCustomer(id, req));
    }

    @GetMapping("/accounts")
    public ResponseEntity<List<AccountDto>> getAccounts(@RequestParam(required = false) Long userId) {
        return ResponseEntity.ok(adminService.getAllAccounts(userId));
    }

    @PatchMapping("/accounts/{id}/status")
    public ResponseEntity<AccountDto> updateAccountStatus(@PathVariable Long id,
                                                          @Valid @RequestBody AdminAccountStatusRequest req) {
        return ResponseEntity.ok(adminService.updateAccountStatus(id, req.getStatus()));
    }

    @GetMapping("/transactions")
    public ResponseEntity<List<TransactionDto>> getTransactions(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String type) {
        return ResponseEntity.ok(adminService.getAllTransactions(search, type));
    }

    @GetMapping("/complaints")
    public ResponseEntity<List<ComplaintDto>> getComplaints() {
        return ResponseEntity.ok(adminService.getAllComplaints());
    }

    @PatchMapping("/complaints/{id}/status")
    public ResponseEntity<ComplaintDto> updateComplaintStatus(@PathVariable Long id,
                                                              @Valid @RequestBody ComplaintStatusRequest req) {
        return ResponseEntity.ok(adminService.updateComplaintStatus(id, req.getStatus()));
    }

    @GetMapping("/logs")
    public ResponseEntity<List<ActivityLogDto>> getLogs() {
        return ResponseEntity.ok(adminService.getSystemActivityLogs());
    }

    @GetMapping("/reports/csv")
    public ResponseEntity<String> exportSystemCsv() {
        String csv = adminService.exportSystemCsvReport();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=smartbank-admin-system-report.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }
}
