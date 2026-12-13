package com.smartbanking.repository;

import com.smartbanking.entity.ActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {
    @Query("SELECT a FROM ActivityLog a LEFT JOIN FETCH a.user ORDER BY a.activityDate DESC, a.id DESC")
    List<ActivityLog> findAllWithUserOrderByDateDesc();

    List<ActivityLog> findTop50ByUserIdOrderByActivityDateDescIdDesc(Long userId);
}
