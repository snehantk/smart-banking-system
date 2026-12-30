package com.smartbanking.repository;

import com.smartbanking.entity.Account;
import com.smartbanking.entity.AccountStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import javax.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {
    @Query("SELECT a FROM Account a JOIN FETCH a.user WHERE a.user.id = :userId ORDER BY a.createdAt ASC")
    List<Account> findByUserIdOrderByCreatedAtAsc(@Param("userId") Long userId);

    Optional<Account> findByAccountNumber(String accountNumber);
    boolean existsByAccountNumber(String accountNumber);

    @Query("SELECT a FROM Account a JOIN FETCH a.user ORDER BY a.createdAt DESC")
    List<Account> findAllByOrderByCreatedAtDesc();
    long countByStatus(AccountStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Account a WHERE a.id = :id")
    Optional<Account> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Account a WHERE a.accountNumber = :accountNumber")
    Optional<Account> findByAccountNumberForUpdate(@Param("accountNumber") String accountNumber);

    @Query("SELECT COALESCE(SUM(a.balance), 0) FROM Account a WHERE a.user.id = :userId AND a.status <> 'CLOSED'")
    BigDecimal sumActiveBalanceByUserId(@Param("userId") Long userId);

    @Query("SELECT COALESCE(SUM(a.balance), 0) FROM Account a WHERE a.status <> 'CLOSED'")
    BigDecimal sumAllSystemBalances();

    @Query("SELECT COUNT(a), COALESCE(SUM(CASE WHEN a.status = 'ACTIVE' THEN 1 ELSE 0 END), 0), " +
           "COALESCE(SUM(CASE WHEN a.status <> 'CLOSED' THEN a.balance ELSE 0 END), 0) FROM Account a")
    List<Object[]> summarizeAccountStats();
}
