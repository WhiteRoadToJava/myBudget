package com.mybudget.server.dto.project;

// What the invited person sees before accepting: who invites him, to which project, as whom
public record WorkerInviteInfo(String ownerName, String projectName, String workerName) {
}