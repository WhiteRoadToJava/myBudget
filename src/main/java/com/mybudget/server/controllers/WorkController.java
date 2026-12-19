package com.mybudget.server.controllers;

import com.mybudget.server.dto.project.*;
import com.mybudget.server.services.project.ProjectMessageService;
import com.mybudget.server.services.project.WorkerAccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// "My work": the signed-in user as a worker in other people's projects (phase 5B, read only).
// Not blocked by an ended subscription (WebConfig).
@RestController
@RequestMapping("/api/user/work")
@RequiredArgsConstructor
public class WorkController {
    private final WorkerAccountService workerAccountService;
    private final ProjectMessageService projectMessageService;
    @GetMapping
    public ResponseEntity<List<MyWork>> myWork() {
        return ResponseEntity.ok(workerAccountService.myWork());
    }

    @GetMapping("/{projectId}/{workerId}/attendance")
    public ResponseEntity<List<AttendanceResponse>> attendance(@PathVariable String projectId, @PathVariable String workerId,
                                                               @RequestParam(required = false) String month) {
        return ResponseEntity.ok(workerAccountService.attendance(projectId, workerId, month));
    }

    // his thread with the project (the owner's messages become read)
    @GetMapping("/{projectId}/{workerId}/messages")
    public ResponseEntity<List<MessageResponse>> messages(@PathVariable String projectId, @PathVariable String workerId) {
        return ResponseEntity.ok(projectMessageService.workerThread(projectId, workerId));
    }

    // a message, or an objection about a day or a payment
    @PostMapping("/{projectId}/{workerId}/messages")
    public ResponseEntity<MessageResponse> send(@PathVariable String projectId, @PathVariable String workerId,
                                                @RequestBody MessageRequest message) {
        return ResponseEntity.ok(projectMessageService.workerSend(projectId, workerId, message));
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