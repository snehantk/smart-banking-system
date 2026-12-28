package com.smartbanking.repository;

import com.smartbanking.entity.Complaint;
import com.smartbanking.entity.ComplaintStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {
    @Query("SELECT c FROM Complaint c JOIN FETCH c.user WHERE c.user.id = :userId ORDER BY c.createdAt DESC")
    List<Complaint> findByUserIdOrderByCreatedAtDesc(@Param("userId") Long userId);

    @Query("SELECT c FROM Complaint c JOIN FETCH c.user ORDER BY c.createdAt DESC")
    List<Complaint> findAllWithUserOrderByCreatedAtDesc();

    long countByStatus(ComplaintStatus status);
}
