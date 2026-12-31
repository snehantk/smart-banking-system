package com.smartbanking.service;

import com.smartbanking.config.JwtUtil;
import com.smartbanking.dto.AuthResponse;
import com.smartbanking.dto.LoginRequest;
import com.smartbanking.dto.RegisterRequest;
import com.smartbanking.dto.UserSummaryDto;
import com.smartbanking.entity.*;
import com.smartbanking.exception.BadRequestException;
import com.smartbanking.exception.ConflictException;
import com.smartbanking.exception.UnauthorizedException;
import com.smartbanking.repository.AccountRepository;
import com.smartbanking.repository.TransactionRepository;
import com.smartbanking.repository.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;

@Service
public class AuthService {

    private static final BigDecimal WELCOME_SIMULATED_BALANCE = new BigDecimal("10000.00");
    private final SecureRandom random = new SecureRandom();

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final ActivityLogService activityLogService;

    public AuthService(UserRepository userRepository,
                       AccountRepository accountRepository,
                       TransactionRepository transactionRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtUtil jwtUtil,
                       ActivityLogService activityLogService) {
        this.userRepository = userRepository;
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
        this.activityLogService = activityLogService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = req.getEmail().trim().toLowerCase();
        if (!req.getPassword().equals(req.getConfirmPassword())) {
            throw new BadRequestException("Password and Confirm Password do not match.");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email address already exists.");
        }

        User user = new User();
        user.setFullName(req.getFullName().trim());
        user.setEmail(email);
        user.setPhone(req.getPhone().trim());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setRole(Role.ROLE_USER);
        User savedUser = userRepository.save(user);

        // Provision a simulated primary Savings account for immediate academic demo usage
        Account primaryAccount = new Account();
        primaryAccount.setUser(savedUser);
        primaryAccount.setAccountNumber(generateUniqueAccountNumber("SB"));
        primaryAccount.setAccountType(AccountType.SAVINGS);
        primaryAccount.setBalance(WELCOME_SIMULATED_BALANCE);
        primaryAccount.setStatus(AccountStatus.ACTIVE);
        Account savedAccount = accountRepository.save(primaryAccount);

        Transaction welcomeTx = new Transaction();
        welcomeTx.setReceiverAccount(savedAccount);
        welcomeTx.setTransactionType(TransactionType.DEPOSIT);
        welcomeTx.setAmount(WELCOME_SIMULATED_BALANCE);
        welcomeTx.setDescription("Simulated Welcome Opening Balance (Academic Demo)");
        welcomeTx.setStatus(TransactionStatus.SUCCESS);
        transactionRepository.save(welcomeTx);

        activityLogService.log(savedUser, "Registered new customer account and opened " + savedAccount.getAccountNumber());

        String token = jwtUtil.generateToken(savedUser.getEmail(), savedUser.getRole().name(), savedUser.getId());
        return new AuthResponse(token, toUserDto(savedUser));
    }

    public AuthResponse login(LoginRequest req, boolean adminPortal) {
        String email = req.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmail(email)
                .orElseGet(() -> userRepository.findByEmailIgnoreCase(email)
                        .orElseThrow(() -> new UnauthorizedException("Invalid email or password.")));

        if (!passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            throw new UnauthorizedException("Invalid email or password.");
        }

        if (adminPortal && user.getRole() != Role.ROLE_ADMIN) {
            throw new UnauthorizedException("Administrator privileges are required for the Admin portal.");
        }

        if (user.getPassword() != null && !user.getPassword().startsWith("$2a$06$")) {
            user.setPassword(passwordEncoder.encode(req.getPassword()));
            userRepository.save(user);
        }

        activityLogService.logAsync(user.getId(), adminPortal ? "Admin logged into Admin Dashboard" : "Logged into customer portal");
        String token = jwtUtil.generateToken(user.getEmail(), user.getRole().name(), user.getId());
        return new AuthResponse(token, toUserDto(user));
    }

    public UserSummaryDto toUserDto(User u) {
        UserSummaryDto dto = new UserSummaryDto();
        dto.setId(u.getId());
        dto.setFullName(u.getFullName());
        dto.setEmail(u.getEmail());
        dto.setPhone(u.getPhone());
        dto.setRole(u.getRole().name());
        dto.setCreatedAt(u.getCreatedAt());
        return dto;
    }

    public String generateUniqueAccountNumber(String prefix) {
        String candidate;
        do {
            long num = 1000000000L + (long) (random.nextDouble() * 8999999999L);
            candidate = prefix + num;
        } while (accountRepository.existsByAccountNumber(candidate));
        return candidate;
    }
}
