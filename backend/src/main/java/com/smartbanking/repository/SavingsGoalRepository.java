package com.smartbanking.repository;

import com.smartbanking.entity.SavingsGoal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface SavingsGoalRepository extends JpaRepository<SavingsGoal, Long> {
    List<SavingsGoal> findByUserIdOrderByTargetDateAscIdDesc(Long userId);

    @Query("SELECT COALESCE(SUM(s.savedAmount), 0) FROM SavingsGoal s WHERE s.user.id = :userId")
    BigDecimal sumSavedByUserId(@Param("userId") Long userId);
}
