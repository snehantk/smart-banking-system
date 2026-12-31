package com.smartbanking.config;

import com.smartbanking.entity.*;
import com.smartbanking.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final IncomeRepository incomeRepository;
    private final ExpenseRepository expenseRepository;
    private final BudgetRepository budgetRepository;
    private final SavingsGoalRepository savingsGoalRepository;
    private final ComplaintRepository complaintRepository;
    private final ActivityLogRepository activityLogRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed-demo-data:true}")
    private boolean seedDemoData;

    public DataInitializer(UserRepository userRepository,
                           AccountRepository accountRepository,
                           TransactionRepository transactionRepository,
                           IncomeRepository incomeRepository,
                           ExpenseRepository expenseRepository,
                           BudgetRepository budgetRepository,
                           SavingsGoalRepository savingsGoalRepository,
                           ComplaintRepository complaintRepository,
                           ActivityLogRepository activityLogRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.incomeRepository = incomeRepository;
        this.expenseRepository = expenseRepository;
        this.budgetRepository = budgetRepository;
        this.savingsGoalRepository = savingsGoalRepository;
        this.complaintRepository = complaintRepository;
        this.activityLogRepository = activityLogRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedDemoData || userRepository.count() > 0) {
            warmAuthEngine();
            return;
        }

        log.info("Seeding academic demo dataset for Smart Banking & Financial Management System...");

        User admin = createUser("System Administrator", "admin@smartbank.demo", "9800000001", "Admin@123", Role.ROLE_ADMIN);
        User aarav = createUser("Aarav Sharma", "aarav@smartbank.demo", "9876543210", "Demo@123", Role.ROLE_USER);
        User priya = createUser("Priya Nair", "priya@smartbank.demo", "9876543211", "Demo@123", Role.ROLE_USER);

        Account aaravSavings = createAccount(aarav, "SB1000245890", AccountType.SAVINGS, new BigDecimal("85400.00"), AccountStatus.ACTIVE);
        Account aaravCurrent = createAccount(aarav, "CR1000245891", AccountType.CURRENT, new BigDecimal("32500.00"), AccountStatus.ACTIVE);
        Account priyaSavings = createAccount(priya, "SB1000389120", AccountType.SAVINGS, new BigDecimal("64200.00"), AccountStatus.ACTIVE);

        createTx(null, aaravSavings, TransactionType.DEPOSIT, new BigDecimal("95000.00"), "Simulated Opening Salary Credit (Demo)", LocalDateTime.now().minusDays(18));
        createTx(aaravSavings, null, TransactionType.WITHDRAWAL, new BigDecimal("4600.00"), "Simulated ATM Cash Withdrawal (Demo)", LocalDateTime.now().minusDays(12));
        createTx(aaravSavings, aaravCurrent, TransactionType.TRANSFER, new BigDecimal("5000.00"), "Internal Savings to Current Transfer (Demo)", LocalDateTime.now().minusDays(7));
        createTx(null, priyaSavings, TransactionType.DEPOSIT, new BigDecimal("64200.00"), "Simulated Initial Deposit (Demo)", LocalDateTime.now().minusDays(10));

        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);

        createIncome(aarav, "Salary", new BigDecimal("75000.00"), "Monthly Software Engineering Salary (Demo)", monthStart);
        createIncome(aarav, "Freelancing", new BigDecimal("18500.00"), "UI/UX Dashboard Freelance Project (Demo)", monthStart.plusDays(3));
        createIncome(aarav, "Investments", new BigDecimal("4200.00"), "Mutual Fund Dividend Payout (Demo)", monthStart.plusDays(6));
        createIncome(aarav, "Salary", new BigDecimal("75000.00"), "Previous Month Salary (Demo)", monthStart.minusMonths(1));
        createIncome(priya, "Salary", new BigDecimal("62000.00"), "Monthly Product Analyst Salary (Demo)", monthStart);

        createExpense(aarav, "Food", new BigDecimal("6400.00"), "Groceries & Dining Out (Demo)", monthStart.plusDays(1));
        createExpense(aarav, "Bills", new BigDecimal("4850.00"), "Electricity, Fiber Internet & Mobile Bill (Demo)", monthStart.plusDays(2));
        createExpense(aarav, "Transportation", new BigDecimal("2900.00"), "Metro Pass & Fuel (Demo)", monthStart.plusDays(4));
        createExpense(aarav, "Shopping", new BigDecimal("7200.00"), "Workstation Accessories (Demo)", monthStart.plusDays(5));
        createExpense(aarav, "Healthcare", new BigDecimal("1800.00"), "Pharmacy & Health Checkup (Demo)", monthStart.plusDays(6));
        createExpense(aarav, "Education", new BigDecimal("3500.00"), "Online Cloud Architecture Course (Demo)", monthStart.plusDays(7));
        createExpense(aarav, "Entertainment", new BigDecimal("1650.00"), "Streaming & Weekend Movie (Demo)", monthStart.plusDays(8));
        createExpense(aarav, "Food", new BigDecimal("5900.00"), "Previous Month Groceries (Demo)", monthStart.minusMonths(1).plusDays(4));
        createExpense(aarav, "Bills", new BigDecimal("4600.00"), "Previous Month Utilities (Demo)", monthStart.minusMonths(1).plusDays(7));

        createBudget(aarav, "Food", new BigDecimal("10000.00"), today.getMonthValue(), today.getYear());
        createBudget(aarav, "Shopping", new BigDecimal("8000.00"), today.getMonthValue(), today.getYear());
        createBudget(aarav, "Bills", new BigDecimal("6000.00"), today.getMonthValue(), today.getYear());
        createBudget(aarav, "Transportation", new BigDecimal("4500.00"), today.getMonthValue(), today.getYear());
        createBudget(aarav, "Entertainment", new BigDecimal("3000.00"), today.getMonthValue(), today.getYear());

        createGoal(aarav, "Buy a Laptop", new BigDecimal("60000.00"), new BigDecimal("25000.00"), today.plusDays(90), GoalStatus.IN_PROGRESS);
        createGoal(aarav, "Emergency Reserve Fund", new BigDecimal("150000.00"), new BigDecimal("95000.00"), today.plusDays(180), GoalStatus.IN_PROGRESS);
        createGoal(aarav, "Certification Exam Fee", new BigDecimal("15000.00"), new BigDecimal("15000.00"), today.plusDays(15), GoalStatus.COMPLETED);

        createComplaint(aarav, "Delayed SMS alert on simulated transfer", "Received transfer confirmation immediately on dashboard, but simulated notification log appeared late.", ComplaintStatus.OPEN);
        createComplaint(priya, "Request to verify account statement export", "Need clarification on CSV date filter format for last quarter.", ComplaintStatus.RESOLVED);

        createLog(admin, "System initialized with academic demo dataset");
        createLog(aarav, "Demo customer account provisioned (SB1000245890)");
        createLog(priya, "Demo customer account provisioned (SB1000389120)");

        log.info("Demo dataset seeded successfully.");
        warmAuthEngine();
    }

    private void warmAuthEngine() {
        try {
            userRepository.findByEmail("aarav@smartbank.demo")
                    .ifPresent(u -> passwordEncoder.matches("warmup-probe", u.getPassword()));
        } catch (Exception ignored) {
        }
    }

    private User createUser(String name, String email, String phone, String rawPassword, Role role) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPhone(phone);
        u.setPassword(passwordEncoder.encode(rawPassword));
        u.setRole(role);
        return userRepository.save(u);
    }

    private Account createAccount(User user, String number, AccountType type, BigDecimal balance, AccountStatus status) {
        Account a = new Account();
        a.setUser(user);
        a.setAccountNumber(number);
        a.setAccountType(type);
        a.setBalance(balance);
        a.setStatus(status);
        return accountRepository.save(a);
    }

    private void createTx(Account sender, Account receiver, TransactionType type, BigDecimal amount, String desc, LocalDateTime date) {
        Transaction t = new Transaction();
        t.setSenderAccount(sender);
        t.setReceiverAccount(receiver);
        t.setTransactionType(type);
        t.setAmount(amount);
        t.setDescription(desc);
        t.setStatus(TransactionStatus.SUCCESS);
        t.setTransactionDate(date);
        transactionRepository.save(t);
    }

    private void createIncome(User user, String category, BigDecimal amount, String desc, LocalDate date) {
        Income i = new Income();
        i.setUser(user);
        i.setCategory(category);
        i.setAmount(amount);
        i.setDescription(desc);
        i.setIncomeDate(date);
        incomeRepository.save(i);
    }

    private void createExpense(User user, String category, BigDecimal amount, String desc, LocalDate date) {
        Expense e = new Expense();
        e.setUser(user);
        e.setCategory(category);
        e.setAmount(amount);
        e.setDescription(desc);
        e.setExpenseDate(date);
        expenseRepository.save(e);
    }

    private void createBudget(User user, String category, BigDecimal amount, int month, int year) {
        Budget b = new Budget();
        b.setUser(user);
        b.setCategory(category);
        b.setBudgetAmount(amount);
        b.setMonth(month);
        b.setYear(year);
        budgetRepository.save(b);
    }

    private void createGoal(User user, String name, BigDecimal target, BigDecimal saved, LocalDate targetDate, GoalStatus status) {
        SavingsGoal g = new SavingsGoal();
        g.setUser(user);
        g.setGoalName(name);
        g.setTargetAmount(target);
        g.setSavedAmount(saved);
        g.setTargetDate(targetDate);
        g.setStatus(status);
        savingsGoalRepository.save(g);
    }

    private void createComplaint(User user, String subject, String desc, ComplaintStatus status) {
        Complaint c = new Complaint();
        c.setUser(user);
        c.setSubject(subject);
        c.setDescription(desc);
        c.setStatus(status);
        complaintRepository.save(c);
    }

    private void createLog(User user, String activity) {
        ActivityLog l = new ActivityLog();
        l.setUser(user);
        l.setActivity(activity);
        activityLogRepository.save(l);
    }
}
