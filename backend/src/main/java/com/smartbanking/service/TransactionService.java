package com.smartbanking.service;

import com.smartbanking.dto.DepositWithdrawRequest;
import com.smartbanking.dto.TransactionDto;
import com.smartbanking.dto.TransferRequest;
import com.smartbanking.entity.*;
import com.smartbanking.exception.BadRequestException;
import com.smartbanking.exception.InsufficientBalanceException;
import com.smartbanking.exception.ResourceNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import com.smartbanking.repository.AccountRepository;
import com.smartbanking.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final CurrentUserService currentUserService;
    private final ActivityLogService activityLogService;

    public TransactionService(TransactionRepository transactionRepository,
                              AccountRepository accountRepository,
                              CurrentUserService currentUserService,
                              ActivityLogService activityLogService) {
        this.transactionRepository = transactionRepository;
        this.accountRepository = accountRepository;
        this.currentUserService = currentUserService;
        this.activityLogService = activityLogService;
    }

    @Transactional
    public TransactionDto deposit(DepositWithdrawRequest req) {
        User user = currentUserService.getCurrentUser();
        validatePositiveAmount(req.getAmount());

        Account account = accountRepository.findByIdForUpdate(req.getAccountId())
                .orElseThrow(() -> new ResourceNotFoundException("Account not found."));
        verifyOwnershipAndActive(account, user);

        account.setBalance(account.getBalance().add(req.getAmount()));
        accountRepository.save(account);

        Transaction tx = new Transaction();
        tx.setReceiverAccount(account);
        tx.setTransactionType(TransactionType.DEPOSIT);
        tx.setAmount(req.getAmount());
        tx.setDescription(StringUtils.hasText(req.getDescription())
                ? req.getDescription().trim()
                : "Simulated Cash/Online Deposit");
        tx.setStatus(TransactionStatus.SUCCESS);
        Transaction saved = transactionRepository.save(tx);

        activityLogService.log(user, "Deposited " + req.getAmount() + " into " + account.getAccountNumber());
        return toDto(saved);
    }

    @Transactional
    public TransactionDto withdraw(DepositWithdrawRequest req) {
        User user = currentUserService.getCurrentUser();
        validatePositiveAmount(req.getAmount());

        Account account = accountRepository.findByIdForUpdate(req.getAccountId())
                .orElseThrow(() -> new ResourceNotFoundException("Account not found."));
        verifyOwnershipAndActive(account, user);

        if (account.getBalance().compareTo(req.getAmount()) < 0) {
            throw new InsufficientBalanceException("Insufficient balance. Available balance is " + account.getBalance());
        }

        account.setBalance(account.getBalance().subtract(req.getAmount()));
        accountRepository.save(account);

        Transaction tx = new Transaction();
        tx.setSenderAccount(account);
        tx.setTransactionType(TransactionType.WITHDRAWAL);
        tx.setAmount(req.getAmount());
        tx.setDescription(StringUtils.hasText(req.getDescription())
                ? req.getDescription().trim()
                : "Simulated ATM/Account Withdrawal");
        tx.setStatus(TransactionStatus.SUCCESS);
        Transaction saved = transactionRepository.save(tx);

        activityLogService.log(user, "Withdrew " + req.getAmount() + " from " + account.getAccountNumber());
        return toDto(saved);
    }

    @Transactional
    public TransactionDto transfer(TransferRequest req) {
        User user = currentUserService.getCurrentUser();
        validatePositiveAmount(req.getAmount());

        String targetNumber = req.getReceiverAccountNumber().trim().toUpperCase();
        Account receiverPreview = accountRepository.findByAccountNumber(targetNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Receiver account number '" + targetNumber + "' does not exist."));

        if (receiverPreview.getId().equals(req.getSenderAccountId())) {
            throw new BadRequestException("Cannot transfer money to the exact same account.");
        }

        // Lock accounts in deterministic ID order to avoid deadlocks under concurrent transfers
        Long firstId = Math.min(req.getSenderAccountId(), receiverPreview.getId());
        Long secondId = Math.max(req.getSenderAccountId(), receiverPreview.getId());
        Account firstLocked = accountRepository.findByIdForUpdate(firstId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found."));
        Account secondLocked = accountRepository.findByIdForUpdate(secondId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found."));

        Account sender = firstLocked.getId().equals(req.getSenderAccountId()) ? firstLocked : secondLocked;
        Account receiver = firstLocked.getId().equals(receiverPreview.getId()) ? firstLocked : secondLocked;

        verifyOwnershipAndActive(sender, user);
        if (receiver.getStatus() != AccountStatus.ACTIVE) {
            throw new BadRequestException("Destination account is " + receiver.getStatus().name() + " and cannot receive transfers.");
        }

        if (sender.getBalance().compareTo(req.getAmount()) < 0) {
            throw new InsufficientBalanceException("Insufficient balance for transfer. Available: " + sender.getBalance());
        }

        sender.setBalance(sender.getBalance().subtract(req.getAmount()));
        receiver.setBalance(receiver.getBalance().add(req.getAmount()));
        accountRepository.save(sender);
        accountRepository.save(receiver);

        Transaction tx = new Transaction();
        tx.setSenderAccount(sender);
        tx.setReceiverAccount(receiver);
        tx.setTransactionType(TransactionType.TRANSFER);
        tx.setAmount(req.getAmount());
        tx.setDescription(StringUtils.hasText(req.getDescription())
                ? req.getDescription().trim()
                : "Simulated Fund Transfer to " + receiver.getAccountNumber());
        tx.setStatus(TransactionStatus.SUCCESS);
        Transaction saved = transactionRepository.save(tx);

        activityLogService.log(user, "Transferred " + req.getAmount() + " from " + sender.getAccountNumber() + " to " + receiver.getAccountNumber());
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public List<TransactionDto> getMyTransactions(String search, String type, LocalDate startDate, LocalDate endDate) {
        User user = currentUserService.getCurrentUser();
        List<Transaction> all = transactionRepository.findAllForUser(user.getId());
        return filterTransactions(all, search, type, startDate, endDate);
    }

    @Transactional(readOnly = true)
    public TransactionDto getTransactionById(Long id) {
        User user = currentUserService.getCurrentUser();
        Transaction tx = transactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found."));
        boolean isSender = tx.getSenderAccount() != null && tx.getSenderAccount().getUser().getId().equals(user.getId());
        boolean isReceiver = tx.getReceiverAccount() != null && tx.getReceiverAccount().getUser().getId().equals(user.getId());
        if (!isSender && !isReceiver && user.getRole() != Role.ROLE_ADMIN) {
            throw new AccessDeniedException("You do not have access to this transaction.");
        }
        return toDto(tx);
    }

    public List<TransactionDto> filterTransactions(List<Transaction> source, String search, String type, LocalDate startDate, LocalDate endDate) {
        String q = StringUtils.hasText(search) ? search.trim().toLowerCase() : null;
        String tType = StringUtils.hasText(type) && !"ALL".equalsIgnoreCase(type) ? type.trim().toUpperCase() : null;
        LocalDateTime startDt = startDate != null ? startDate.atStartOfDay() : null;
        LocalDateTime endDt = endDate != null ? endDate.atTime(LocalTime.MAX) : null;

        return source.stream()
                .filter(t -> tType == null || t.getTransactionType().name().equals(tType))
                .filter(t -> startDt == null || !t.getTransactionDate().isBefore(startDt))
                .filter(t -> endDt == null || !t.getTransactionDate().isAfter(endDt))
                .filter(t -> {
                    if (q == null) return true;
                    String ref = ("TXN-" + String.format("%06d", t.getId())).toLowerCase();
                    String desc = t.getDescription() != null ? t.getDescription().toLowerCase() : "";
                    String senderNum = t.getSenderAccount() != null ? t.getSenderAccount().getAccountNumber().toLowerCase() : "";
                    String recvNum = t.getReceiverAccount() != null ? t.getReceiverAccount().getAccountNumber().toLowerCase() : "";
                    return ref.contains(q) || String.valueOf(t.getId()).contains(q)
                            || desc.contains(q) || senderNum.contains(q) || recvNum.contains(q);
                })
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    public TransactionDto toDto(Transaction t) {
        TransactionDto dto = new TransactionDto();
        dto.setId(t.getId());
        dto.setTransactionRef("TXN-" + String.format("%06d", t.getId()));
        if (t.getSenderAccount() != null) {
            dto.setSenderAccountId(t.getSenderAccount().getId());
            dto.setSenderAccountNumber(t.getSenderAccount().getAccountNumber());
            dto.setSenderOwnerName(t.getSenderAccount().getUser().getFullName());
        }
        if (t.getReceiverAccount() != null) {
            dto.setReceiverAccountId(t.getReceiverAccount().getId());
            dto.setReceiverAccountNumber(t.getReceiverAccount().getAccountNumber());
            dto.setReceiverOwnerName(t.getReceiverAccount().getUser().getFullName());
        }
        dto.setTransactionType(t.getTransactionType().name());
        dto.setAmount(t.getAmount());
        dto.setDescription(t.getDescription());
        dto.setStatus(t.getStatus().name());
        dto.setTransactionDate(t.getTransactionDate());
        return dto;
    }

    private void validatePositiveAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Transaction amount must be greater than zero.");
        }
    }

    private void verifyOwnershipAndActive(Account account, User user) {
        if (!account.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("You are not authorized to operate on this account.");
        }
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new BadRequestException("Account " + account.getAccountNumber() + " is " + account.getStatus().name() + " and cannot be used for transactions.");
        }
    }
}
