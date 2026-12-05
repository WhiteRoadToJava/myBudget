package com.mybudget.server.controllers.admin;

import com.mybudget.server.dto.admin.UserLimitsRequest;
import com.mybudget.server.dto.admin.UserLimitsResponse;
import com.mybudget.server.services.admin.AdminLimitsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// One user's limits: the admin sees them with what the user has, and changes them
@RestController
@RequestMapping("/api/admin/users/{userId}/limits")
@RequiredArgsConstructor
public class AdminLimitsController {
    private final AdminLimitsService adminLimitsService;

    @GetMapping
    public ResponseEntity<UserLimitsResponse> get(@PathVariable String userId) {
        return ResponseEntity.ok(adminLimitsService.get(userId));
    }

    @PutMapping
    public ResponseEntity<UserLimitsResponse> update(@PathVariable String userId,
                                                     @Valid @RequestBody UserLimitsRequest request) {
        return ResponseEntity.ok(adminLimitsService.update(userId, request));
    }
}