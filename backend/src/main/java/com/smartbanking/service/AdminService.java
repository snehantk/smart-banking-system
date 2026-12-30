package com.smartbanking.service;

import com.smartbanking.dto.*;
import com.smartbanking.entity.*;
import com.smartbanking.exception.ResourceNotFoundException;
import com.smartbanking.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PreDestroy;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final ComplaintRepository complaintRepository;
    private final ActivityLogRepository activityLogRepository;
    private final AuthService authService;
    private final AccountService accountService;
    private final TransactionService transactionService;
    private final ComplaintService complaintService;
    private final CurrentUserService currentUserService;
    private final ActivityLogService activityLogService;
    private final ExecutorService adminReadPool = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "admin-stats-worker");
        t.setDaemon(true);
        return t;
    });

    @PreDestroy
    public void shutdown() {
        adminReadPool.shutdown();
    }

    public AdminService(UserRepository userRepository,
                        AccountRepository accountRepository,
                        TransactionRepository transactionRepository,
                        ComplaintRepository complaintRepository,
                        ActivityLogRepository activityLogRepository,
                        AuthService authService,
                        AccountService accountService,
                        TransactionService transactionService,
                        ComplaintService complaintService,
                        CurrentUserService currentUserService,
                        ActivityLogService activityLogService) {
        this.userRepository = userRepository;
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.complaintRepository = complaintRepository;
        this.activityLogRepository = activityLogRepository;
        this.authService = authService;
        this.accountService = accountService;
        this.transactionService = transactionService;
        this.complaintService = complaintService;
        this.currentUserService = currentUserService;
        this.activityLogService = activityLogService;
    }

    public AdminStatsDto getSystemStats() {
        CompletableFuture<Long> customersFuture = CompletableFuture.supplyAsync(
                () -> userRepository.countByRole(Role.ROLE_USER), adminReadPool);
        CompletableFuture<List<Object[]>> accountsFuture = CompletableFuture.supplyAsync(
                () -> accountRepository.summarizeAccountStats(), adminReadPool);
        CompletableFuture<List<Object[]>> txFuture = CompletableFuture.supplyAsync(
                () -> transactionRepository.summarizeByTransactionType(), adminReadPool);
        CompletableFuture<Long> complaintsFuture = CompletableFuture.supplyAsync(
                () -> complaintRepository.countByStatus(ComplaintStatus.OPEN), adminReadPool);

        CompletableFuture.allOf(customersFuture, accountsFuture, txFuture, complaintsFuture).join();

        AdminStatsDto stats = new AdminStatsDto();
        stats.setTotalCustomers(customersFuture.join());
        stats.setOpenComplaints(complaintsFuture.join());

        List<Object[]> accRows = accountsFuture.join();
        if (!accRows.isEmpty()) {
            Object[] row = accRows.get(0);
            stats.setTotalAccounts(row[0] != null ? ((Number) row[0]).longValue() : 0L);
            stats.setActiveAccounts(row[1] != null ? ((Number) row[1]).longValue() : 0L);
            stats.setTotalSystemLiquidity(row[2] != null ? (BigDecimal) row[2] : BigDecimal.ZERO);
        } else {
            stats.setTotalAccounts(0L);
            stats.setActiveAccounts(0L);
            stats.setTotalSystemLiquidity(BigDecimal.ZERO);
        }

        long totalTx = 0L;
        BigDecimal depVol = BigDecimal.ZERO;
        BigDecimal wdrVol = BigDecimal.ZERO;
        BigDecimal trVol = BigDecimal.ZERO;
        Map<String, Long> counts = new LinkedHashMap<String, Long>();
        counts.put("DEPOSIT", 0L);
        counts.put("WITHDRAWAL", 0L);
        counts.put("TRANSFER", 0L);

        for (Object[] row : txFuture.join()) {
            if (row[0] == null) continue;
            TransactionType tType = (TransactionType) row[0];
            long cnt = row[1] != null ? ((Number) row[1]).longValue() : 0L;
            BigDecimal sum = row[2] != null ? (BigDecimal) row[2] : BigDecimal.ZERO;
            totalTx += cnt;
            counts.put(tType.name(), cnt);
            if (tType == TransactionType.DEPOSIT) depVol = sum;
            else if (tType == TransactionType.WITHDRAWAL) wdrVol = sum;
            else if (tType == TransactionType.TRANSFER) trVol = sum;
        }

        stats.setTotalTransactions(totalTx);
        stats.setTotalDepositVolume(depVol);
        stats.setTotalWithdrawalVolume(wdrVol);
        stats.setTotalTransferVolume(trVol);
        stats.setTransactionCountsByType(counts);
        return stats;
    }

    public List<UserSummaryDto> getAllCustomers() {
        return userRepository.findByRoleOrderByCreatedAtDesc(Role.ROLE_USER)
                .stream()
                .map(authService::toUserDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public UserSummaryDto updateCustomer(Long userId, AdminUserUpdateRequest req) {
        Long adminId = currentUserService.getCurrentUserId();
        User customer = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found."));
        customer.setFullName(req.getFullName().trim());
        customer.setPhone(req.getPhone().trim());
        User saved = userRepository.save(customer);
        activityLogService.logAsync(adminId, "Admin updated customer info for " + saved.getEmail());
        return authService.toUserDto(saved);
    }

    public List<AccountDto> getAllAccounts(Long userId) {
        List<Account> accounts = userId != null
                ? accountRepository.findByUserIdOrderByCreatedAtAsc(userId)
                : accountRepository.findAllByOrderByCreatedAtDesc();
        return accounts.stream().map(accountService::toDto).collect(Collectors.toList());
    }

    @Transactional
    public AccountDto updateAccountStatus(Long accountId, AccountStatus status) {
        Long adminId = currentUserService.getCurrentUserId();
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found."));
        account.setStatus(status);
        Account saved = accountRepository.save(account);
        activityLogService.logAsync(adminId, "Admin changed account " + saved.getAccountNumber() + " status to " + status.name());
        return accountService.toDto(saved);
    }

    public List<TransactionDto> getAllTransactions(String search, String type) {
        List<Transaction> all = transactionRepository.findAllWithAccountsOrderByDateDesc();
        return transactionService.filterTransactions(all, search, type, null, null);
    }

    public List<ComplaintDto> getAllComplaints() {
        return complaintRepository.findAllWithUserOrderByCreatedAtDesc()
                .stream()
                .map(complaintService::toDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public ComplaintDto updateComplaintStatus(Long complaintId, ComplaintStatus status) {
        Long adminId = currentUserService.getCurrentUserId();
        Complaint complaint = complaintRepository.findById(complaintId)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found."));
        complaint.setStatus(status);
        Complaint saved = complaintRepository.save(complaint);
        activityLogService.logAsync(adminId, "Admin updated complaint #" + complaintId + " status to " + status.name());
        return complaintService.toDto(saved);
    }

    public List<ActivityLogDto> getSystemActivityLogs() {
        return activityLogRepository.findAllWithUserOrderByDateDesc()
                .stream()
                .limit(100)
                .map(l -> {
                    ActivityLogDto dto = new ActivityLogDto();
                    dto.setId(l.getId());
                    if (l.getUser() != null) {
                        dto.setUserId(l.getUser().getId());
                        dto.setUserName(l.getUser().getFullName());
                        dto.setUserEmail(l.getUser().getEmail());
                    }
                    dto.setActivity(l.getActivity());
                    dto.setActivityDate(l.getActivityDate());
                    return dto;
                })
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public String exportSystemCsvReport() {
        AdminStatsDto s = getSystemStats();
        List<AccountDto> accounts = getAllAccounts(null);
        List<TransactionDto> txs = getAllTransactions(null, null);

        StringBuilder sb = new StringBuilder();
        sb.append("SMART BANKING SYSTEM - ADMIN REPORT\n");
        sb.append("Total Customers,").append(s.getTotalCustomers()).append("\n");
        sb.append("Total Accounts,").append(s.getTotalAccounts()).append("\n");
        sb.append("Active Accounts,").append(s.getActiveAccounts()).append("\n");
        sb.append("Total System Liquidity,").append(s.getTotalSystemLiquidity()).append("\n");
        sb.append("Total Transactions,").append(s.getTotalTransactions()).append("\n");
        sb.append("Open Complaints,").append(s.getOpenComplaints()).append("\n\n");

        sb.append("ACCOUNTS\n");
        sb.append("ID,AccountNumber,Owner,Email,Type,Balance,Status\n");
        for (AccountDto a : accounts) {
            sb.append(a.getId()).append(',')
              .append(csv(a.getAccountNumber())).append(',')
              .append(csv(a.getOwnerName())).append(',')
              .append(csv(a.getOwnerEmail())).append(',')
              .append(csv(a.getAccountType())).append(',')
              .append(a.getBalance()).append(',')
              .append(csv(a.getStatus())).append('\n');
        }

        sb.append("\nSYSTEM TRANSACTIONS\n");
        sb.append("Ref,Type,Sender,Receiver,Amount,Status,Date,Description\n");
        for (TransactionDto t : txs) {
            sb.append(csv(t.getTransactionRef())).append(',')
              .append(csv(t.getTransactionType())).append(',')
              .append(csv(t.getSenderAccountNumber())).append(',')
              .append(csv(t.getReceiverAccountNumber())).append(',')
              .append(t.getAmount()).append(',')
              .append(csv(t.getStatus())).append(',')
              .append(csv(String.valueOf(t.getTransactionDate()))).append(',')
              .append(csv(t.getDescription())).append('\n');
        }
        return sb.toString();
    }

    private String csv(String v) {
        if (v == null) return "";
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }
}
