package com.smartbanking.controller;

import com.smartbanking.dto.ComplaintDto;
import com.smartbanking.dto.ComplaintRequest;
import com.smartbanking.service.ComplaintService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/complaints")
public class ComplaintController {

    private final ComplaintService complaintService;

    public ComplaintController(ComplaintService complaintService) {
        this.complaintService = complaintService;
    }

    @GetMapping
    public ResponseEntity<List<ComplaintDto>> getMyComplaints() {
        return ResponseEntity.ok(complaintService.getMyComplaints());
    }

    @PostMapping
    public ResponseEntity<ComplaintDto> createComplaint(@Valid @RequestBody ComplaintRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(complaintService.createComplaint(req));
    }
}
