package com.smartbanking.repository;

import com.smartbanking.entity.Budget;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BudgetRepository extends JpaRepository<Budget, Long> {
    List<Budget> findByUserIdAndYearAndMonthOrderByCategoryAsc(Long userId, Integer year, Integer month);
    List<Budget> findByUserIdOrderByYearDescMonthDescCategoryAsc(Long userId);
    Optional<Budget> findByUserIdAndCategoryIgnoreCaseAndMonthAndYear(Long userId, String category, Integer month, Integer year);
}
