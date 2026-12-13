package com.smartbanking.service;

import com.smartbanking.dto.*;
import com.smartbanking.entity.*;
import com.smartbanking.exception.ResourceNotFoundException;
import com.smartbanking.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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

    @Transactional(readOnly = true)
    public AdminStatsDto getSystemStats() {
        AdminStatsDto stats = new AdminStatsDto();
        stats.setTotalCustomers(userRepository.countByRole(Role.ROLE_USER));
        stats.setTotalAccounts(accountRepository.count());
        stats.setActiveAccounts(accountRepository.countByStatus(AccountStatus.ACTIVE));
        stats.setTotalTransactions(transactionRepository.count());
        BigDecimal liquidity = accountRepository.sumAllSystemBalances();
        stats.setTotalSystemLiquidity(liquidity != null ? liquidity : BigDecimal.ZERO);
        stats.setTotalDepositVolume(safe(transactionRepository.sumAmountByType(TransactionType.DEPOSIT)));
        stats.setTotalWithdrawalVolume(safe(transactionRepository.sumAmountByType(TransactionType.WITHDRAWAL)));
        stats.setTotalTransferVolume(safe(transactionRepository.sumAmountByType(TransactionType.TRANSFER)));
        stats.setOpenComplaints(complaintRepository.countByStatus(ComplaintStatus.OPEN));

        Map<String, Long> counts = new LinkedHashMap<String, Long>();
        counts.put("DEPOSIT", transactionRepository.countByTransactionType(TransactionType.DEPOSIT));
        counts.put("WITHDRAWAL", transactionRepository.countByTransactionType(TransactionType.WITHDRAWAL));
        counts.put("TRANSFER", transactionRepository.countByTransactionType(TransactionType.TRANSFER));
        stats.setTransactionCountsByType(counts);
        return stats;
    }

    @Transactional(readOnly = true)
    public List<UserSummaryDto> getAllCustomers() {
        return userRepository.findByRoleOrderByCreatedAtDesc(Role.ROLE_USER)
                .stream()
                .map(authService::toUserDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public UserSummaryDto updateCustomer(Long userId, AdminUserUpdateRequest req) {
        User admin = currentUserService.getCurrentUser();
        User customer = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found."));
        customer.setFullName(req.getFullName().trim());
        customer.setPhone(req.getPhone().trim());
        User saved = userRepository.save(customer);
        activityLogService.log(admin, "Admin updated customer info for " + saved.getEmail());
        return authService.toUserDto(saved);
    }

    @Transactional(readOnly = true)
    public List<AccountDto> getAllAccounts(Long userId) {
        List<Account> accounts = userId != null
                ? accountRepository.findByUserIdOrderByCreatedAtAsc(userId)
                : accountRepository.findAllByOrderByCreatedAtDesc();
        return accounts.stream().map(accountService::toDto).collect(Collectors.toList());
    }

    @Transactional
    public AccountDto updateAccountStatus(Long accountId, AccountStatus status) {
        User admin = currentUserService.getCurrentUser();
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found."));
        account.setStatus(status);
        Account saved = accountRepository.save(account);
        activityLogService.log(admin, "Admin changed account " + saved.getAccountNumber() + " status to " + status.name());
        return accountService.toDto(saved);
    }

    @Transactional(readOnly = true)
    public List<TransactionDto> getAllTransactions(String search, String type) {
        List<Transaction> all = transactionRepository.findAllWithAccountsOrderByDateDesc();
        return transactionService.filterTransactions(all, search, type, null, null);
    }

    @Transactional(readOnly = true)
    public List<ComplaintDto> getAllComplaints() {
        return complaintRepository.findAllWithUserOrderByCreatedAtDesc()
                .stream()
                .map(complaintService::toDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public ComplaintDto updateComplaintStatus(Long complaintId, ComplaintStatus status) {
        User admin = currentUserService.getCurrentUser();
        Complaint complaint = complaintRepository.findById(complaintId)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found."));
        complaint.setStatus(status);
        Complaint saved = complaintRepository.save(complaint);
        activityLogService.log(admin, "Admin updated complaint #" + complaintId + " status to " + status.name());
        return complaintService.toDto(saved);
    }

    @Transactional(readOnly = true)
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

    private BigDecimal safe(BigDecimal b) {
        return b != null ? b : BigDecimal.ZERO;
    }

    private String csv(String v) {
        if (v == null) return "";
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }
}
