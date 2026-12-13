package com.smartbanking.controller;

import com.smartbanking.dto.SavingsContributionRequest;
import com.smartbanking.dto.SavingsGoalDto;
import com.smartbanking.dto.SavingsGoalRequest;
import com.smartbanking.service.SavingsGoalService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/savings")
public class SavingsGoalController {

    private final SavingsGoalService savingsGoalService;

    public SavingsGoalController(SavingsGoalService savingsGoalService) {
        this.savingsGoalService = savingsGoalService;
    }

    @GetMapping
    public ResponseEntity<List<SavingsGoalDto>> getGoals() {
        return ResponseEntity.ok(savingsGoalService.getMyGoals());
    }

    @PostMapping
    public ResponseEntity<SavingsGoalDto> createGoal(@Valid @RequestBody SavingsGoalRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(savingsGoalService.createGoal(req));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SavingsGoalDto> updateGoal(@PathVariable Long id, @Valid @RequestBody SavingsGoalRequest req) {
        return ResponseEntity.ok(savingsGoalService.updateGoal(id, req));
    }

    @PostMapping("/{id}/contribute")
    public ResponseEntity<SavingsGoalDto> contribute(@PathVariable Long id, @Valid @RequestBody SavingsContributionRequest req) {
        return ResponseEntity.ok(savingsGoalService.contribute(id, req));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteGoal(@PathVariable Long id) {
        savingsGoalService.deleteGoal(id);
        return ResponseEntity.noContent().build();
    }
}
