package com.mybudget.server.controllers;

import com.mybudget.server.dto.project.AttendanceResponse;
import com.mybudget.server.dto.project.MyWork;
import com.mybudget.server.dto.project.WorkerInviteInfo;
import com.mybudget.server.services.project.WorkerAccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// "My work": the signed-in user as a worker in other people's projects (phase 5B, read only).
// Not blocked by an ended subscription (WebConfig).
@RestController
@RequestMapping("/api/user/work")
@RequiredArgsConstructor
public class WorkController {
    private final WorkerAccountService workerAccountService;

    @GetMapping
    public ResponseEntity<List<MyWork>> myWork() {
        return ResponseEntity.ok(workerAccountService.myWork());
    }

    @GetMapping("/{projectId}/{workerId}/attendance")
    public ResponseEntity<List<AttendanceResponse>> attendance(@PathVariable String projectId, @PathVariable String workerId,
                                                               @RequestParam(required = false) String month) {
        return ResponseEntity.ok(workerAccountService.attendance(projectId, workerId, month));
    }

    // who invites, to which project, as whom: shown before accepting
    @GetMapping("/invites/{token}")
    public ResponseEntity<WorkerInviteInfo> invite(@PathVariable String token) {
        return ResponseEntity.ok(workerAccountService.inviteInfo(token));
    }

    @PostMapping("/invites/{token}/accept")
    public ResponseEntity<List<MyWork>> accept(@PathVariable String token) {
        return ResponseEntity.ok(workerAccountService.accept(token));
    }
}