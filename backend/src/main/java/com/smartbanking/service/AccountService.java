package com.smartbanking.service;

import com.smartbanking.dto.AccountDto;
import com.smartbanking.dto.CreateAccountRequest;
import com.smartbanking.entity.*;
import com.smartbanking.exception.BadRequestException;
import com.smartbanking.exception.ResourceNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import com.smartbanking.repository.AccountRepository;
import com.smartbanking.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final CurrentUserService currentUserService;
    private final AuthService authService;
    private final ActivityLogService activityLogService;

    public AccountService(AccountRepository accountRepository,
                          TransactionRepository transactionRepository,
                          CurrentUserService currentUserService,
                          AuthService authService,
                          ActivityLogService activityLogService) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.currentUserService = currentUserService;
        this.authService = authService;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public List<AccountDto> getMyAccounts() {
        User user = currentUserService.getCurrentUser();
        return accountRepository.findByUserIdOrderByCreatedAtAsc(user.getId())
                .stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public AccountDto getMyAccountById(Long id) {
        User user = currentUserService.getCurrentUser();
        Account acc = accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found."));
        if (!acc.getUser().getId().equals(user.getId()) && user.getRole() != Role.ROLE_ADMIN) {
            throw new AccessDeniedException("You do not have access to this account.");
        }
        return toDto(acc);
    }

    @Transactional
    public AccountDto createAccount(CreateAccountRequest req) {
        User user = currentUserService.getCurrentUser();
        List<Account> existing = accountRepository.findByUserIdOrderByCreatedAtAsc(user.getId());
        if (existing.size() >= 5) {
            throw new BadRequestException("Maximum of 5 simulated accounts allowed per user.");
        }

        BigDecimal initial = req.getInitialDeposit() != null ? req.getInitialDeposit() : BigDecimal.ZERO;
        if (initial.compareTo(new BigDecimal("1000000")) > 0) {
            throw new BadRequestException("Simulated initial deposit cannot exceed 1,000,000.");
        }

        String prefix = req.getAccountType() == AccountType.CURRENT ? "CR"
                : req.getAccountType() == AccountType.SALARY ? "SL" : "SB";

        Account account = new Account();
        account.setUser(user);
        account.setAccountNumber(authService.generateUniqueAccountNumber(prefix));
        account.setAccountType(req.getAccountType());
        account.setBalance(initial);
        account.setStatus(AccountStatus.ACTIVE);
        Account saved = accountRepository.save(account);

        if (initial.compareTo(BigDecimal.ZERO) > 0) {
            Transaction tx = new Transaction();
            tx.setReceiverAccount(saved);
            tx.setTransactionType(TransactionType.DEPOSIT);
            tx.setAmount(initial);
            tx.setDescription("Initial Deposit on New " + req.getAccountType().name() + " Account");
            tx.setStatus(TransactionStatus.SUCCESS);
            transactionRepository.save(tx);
        }

        activityLogService.log(user, "Opened new simulated " + req.getAccountType().name() + " account " + saved.getAccountNumber());
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public AccountDto lookupRecipientByNumber(String accountNumber) {
        Account acc = accountRepository.findByAccountNumber(accountNumber.trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Destination account number not found."));
        if (acc.getStatus() != AccountStatus.ACTIVE) {
            throw new BadRequestException("Destination account is currently " + acc.getStatus().name() + ".");
        }
        AccountDto dto = new AccountDto();
        dto.setAccountNumber(acc.getAccountNumber());
        dto.setMaskedAccountNumber(maskAccountNumber(acc.getAccountNumber()));
        dto.setOwnerName(acc.getUser().getFullName());
        dto.setAccountType(acc.getAccountType().name());
        dto.setStatus(acc.getStatus().name());
        return dto;
    }

    public AccountDto toDto(Account a) {
        AccountDto dto = new AccountDto();
        dto.setId(a.getId());
        dto.setUserId(a.getUser().getId());
        dto.setOwnerName(a.getUser().getFullName());
        dto.setOwnerEmail(a.getUser().getEmail());
        dto.setAccountNumber(a.getAccountNumber());
        dto.setMaskedAccountNumber(maskAccountNumber(a.getAccountNumber()));
        dto.setAccountType(a.getAccountType().name());
        dto.setBalance(a.getBalance());
        dto.setStatus(a.getStatus().name());
        dto.setCreatedAt(a.getCreatedAt());
        return dto;
    }

    public static String maskAccountNumber(String accountNumber) {
        if (accountNumber == null || accountNumber.length() <= 4) {
            return "••••";
        }
        String last4 = accountNumber.substring(accountNumber.length() - 4);
        String prefix = accountNumber.length() >= 2 ? accountNumber.substring(0, 2) : "";
        return prefix + " •••• •••• " + last4;
    }
}
