package com.mybudget.server.controllers.admin;

import com.mybudget.server.dto.admin.UserUsage;
import com.mybudget.server.services.admin.AdminUsageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// The users with the most records, to find one who fills the database
@RestController
@RequestMapping("/api/admin/usage")
@RequiredArgsConstructor
public class AdminUsageController {
    private final AdminUsageService adminUsageService;

    @GetMapping
    public ResponseEntity<List<UserUsage>> topUsers(@RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminUsageService.topUsers(size));
    }
}