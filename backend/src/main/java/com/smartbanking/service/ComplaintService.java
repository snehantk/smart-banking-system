package com.smartbanking.service;

import com.smartbanking.dto.ComplaintDto;
import com.smartbanking.dto.ComplaintRequest;
import com.smartbanking.entity.Complaint;
import com.smartbanking.entity.ComplaintStatus;
import com.smartbanking.entity.User;
import com.smartbanking.repository.ComplaintRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ComplaintService {

    private final ComplaintRepository complaintRepository;
    private final CurrentUserService currentUserService;
    private final ActivityLogService activityLogService;

    public ComplaintService(ComplaintRepository complaintRepository,
                            CurrentUserService currentUserService,
                            ActivityLogService activityLogService) {
        this.complaintRepository = complaintRepository;
        this.currentUserService = currentUserService;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public List<ComplaintDto> getMyComplaints() {
        User user = currentUserService.getCurrentUser();
        return complaintRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public ComplaintDto createComplaint(ComplaintRequest req) {
        User user = currentUserService.getCurrentUser();
        Complaint c = new Complaint();
        c.setUser(user);
        c.setSubject(req.getSubject().trim());
        c.setDescription(req.getDescription().trim());
        c.setStatus(ComplaintStatus.OPEN);
        Complaint saved = complaintRepository.save(c);
        activityLogService.log(user, "Submitted support complaint: " + saved.getSubject());
        return toDto(saved);
    }

    public ComplaintDto toDto(Complaint c) {
        ComplaintDto dto = new ComplaintDto();
        dto.setId(c.getId());
        dto.setUserId(c.getUser().getId());
        dto.setUserName(c.getUser().getFullName());
        dto.setUserEmail(c.getUser().getEmail());
        dto.setSubject(c.getSubject());
        dto.setDescription(c.getDescription());
        dto.setStatus(c.getStatus().name());
        dto.setCreatedAt(c.getCreatedAt());
        return dto;
    }
}
