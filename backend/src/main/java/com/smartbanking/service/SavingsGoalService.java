package com.smartbanking.service;

import com.smartbanking.dto.SavingsContributionRequest;
import com.smartbanking.dto.SavingsGoalDto;
import com.smartbanking.dto.SavingsGoalRequest;
import com.smartbanking.entity.*;
import com.smartbanking.exception.BadRequestException;
import com.smartbanking.exception.InsufficientBalanceException;
import com.smartbanking.exception.ResourceNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import com.smartbanking.repository.AccountRepository;
import com.smartbanking.repository.SavingsGoalRepository;
import com.smartbanking.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class SavingsGoalService {

    private final SavingsGoalRepository savingsGoalRepository;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final CurrentUserService currentUserService;
    private final ActivityLogService activityLogService;

    public SavingsGoalService(SavingsGoalRepository savingsGoalRepository,
                              AccountRepository accountRepository,
                              TransactionRepository transactionRepository,
                              CurrentUserService currentUserService,
                              ActivityLogService activityLogService) {
        this.savingsGoalRepository = savingsGoalRepository;
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.currentUserService = currentUserService;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public List<SavingsGoalDto> getMyGoals() {
        User user = currentUserService.getCurrentUser();
        return savingsGoalRepository.findByUserIdOrderByTargetDateAscIdDesc(user.getId())
                .stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public SavingsGoalDto createGoal(SavingsGoalRequest req) {
        User user = currentUserService.getCurrentUser();
        BigDecimal initial = req.getSavedAmount() != null ? req.getSavedAmount() : BigDecimal.ZERO;

        SavingsGoal goal = new SavingsGoal();
        goal.setUser(user);
        goal.setGoalName(req.getGoalName().trim());
        goal.setTargetAmount(req.getTargetAmount());
        goal.setSavedAmount(initial);
        goal.setTargetDate(req.getTargetDate());
        goal.setStatus(initial.compareTo(req.getTargetAmount()) >= 0 ? GoalStatus.COMPLETED : GoalStatus.IN_PROGRESS);
        SavingsGoal saved = savingsGoalRepository.save(goal);

        activityLogService.log(user, "Created savings goal: " + saved.getGoalName());
        return toDto(saved);
    }

    @Transactional
    public SavingsGoalDto updateGoal(Long id, SavingsGoalRequest req) {
        User user = currentUserService.getCurrentUser();
        SavingsGoal goal = savingsGoalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Savings goal not found."));
        if (!goal.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("You cannot edit this savings goal.");
        }
        goal.setGoalName(req.getGoalName().trim());
        goal.setTargetAmount(req.getTargetAmount());
        if (req.getSavedAmount() != null) {
            goal.setSavedAmount(req.getSavedAmount());
        }
        goal.setTargetDate(req.getTargetDate());
        goal.setStatus(goal.getSavedAmount().compareTo(goal.getTargetAmount()) >= 0
                ? GoalStatus.COMPLETED : GoalStatus.IN_PROGRESS);
        return toDto(savingsGoalRepository.save(goal));
    }

    @Transactional
    public SavingsGoalDto contribute(Long id, SavingsContributionRequest req) {
        User user = currentUserService.getCurrentUser();
        SavingsGoal goal = savingsGoalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Savings goal not found."));
        if (!goal.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("You cannot contribute to this savings goal.");
        }
        if (goal.getStatus() == GoalStatus.CANCELLED) {
            throw new BadRequestException("Cannot contribute to a cancelled goal.");
        }

        if (req.getSourceAccountId() != null) {
            Account account = accountRepository.findByIdForUpdate(req.getSourceAccountId())
                    .orElseThrow(() -> new ResourceNotFoundException("Source account not found."));
            if (!account.getUser().getId().equals(user.getId())) {
                throw new AccessDeniedException("You do not own the selected source account.");
            }
            if (account.getStatus() != AccountStatus.ACTIVE) {
                throw new BadRequestException("Selected account is not active.");
            }
            if (account.getBalance().compareTo(req.getAmount()) < 0) {
                throw new InsufficientBalanceException("Insufficient account balance for savings contribution.");
            }
            account.setBalance(account.getBalance().subtract(req.getAmount()));
            accountRepository.save(account);

            Transaction tx = new Transaction();
            tx.setSenderAccount(account);
            tx.setTransactionType(TransactionType.WITHDRAWAL);
            tx.setAmount(req.getAmount());
            tx.setDescription("Savings Goal Contribution: " + goal.getGoalName());
            tx.setStatus(TransactionStatus.SUCCESS);
            transactionRepository.save(tx);
        }

        goal.setSavedAmount(goal.getSavedAmount().add(req.getAmount()));
        if (goal.getSavedAmount().compareTo(goal.getTargetAmount()) >= 0) {
            goal.setStatus(GoalStatus.COMPLETED);
        }
        SavingsGoal updated = savingsGoalRepository.save(goal);
        activityLogService.log(user, "Contributed " + req.getAmount() + " to savings goal: " + goal.getGoalName());
        return toDto(updated);
    }

    @Transactional
    public void deleteGoal(Long id) {
        User user = currentUserService.getCurrentUser();
        SavingsGoal goal = savingsGoalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Savings goal not found."));
        if (!goal.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("You cannot delete this savings goal.");
        }
        savingsGoalRepository.delete(goal);
        activityLogService.log(user, "Deleted savings goal #" + id);
    }

    public SavingsGoalDto toDto(SavingsGoal g) {
        BigDecimal remaining = g.getTargetAmount().subtract(g.getSavedAmount());
        if (remaining.compareTo(BigDecimal.ZERO) < 0) {
            remaining = BigDecimal.ZERO;
        }
        double pct = g.getTargetAmount().compareTo(BigDecimal.ZERO) > 0
                ? g.getSavedAmount().multiply(BigDecimal.valueOf(100))
                        .divide(g.getTargetAmount(), 2, RoundingMode.HALF_UP)
                        .doubleValue()
                : 0.0;
        if (pct > 100.0) {
            pct = 100.0;
        }

        SavingsGoalDto dto = new SavingsGoalDto();
        dto.setId(g.getId());
        dto.setGoalName(g.getGoalName());
        dto.setTargetAmount(g.getTargetAmount());
        dto.setSavedAmount(g.getSavedAmount());
        dto.setRemainingAmount(remaining);
        dto.setProgressPercent(pct);
        dto.setTargetDate(g.getTargetDate());
        dto.setStatus(g.getStatus().name());
        return dto;
    }
}
