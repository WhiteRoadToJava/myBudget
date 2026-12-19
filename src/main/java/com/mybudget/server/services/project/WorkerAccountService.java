package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.AttendanceResponse;
import com.mybudget.server.dto.project.MyWork;
import com.mybudget.server.dto.project.WorkerInviteInfo;
import com.mybudget.server.dto.project.WorkerInviteResponse;
import com.mybudget.server.exeptions.ConflictException;
import com.mybudget.server.exeptions.ResourceNotFoundException;
import com.mybudget.server.modules.Expense;
import com.mybudget.server.modules.User;
import com.mybudget.server.modules.enums.ProjectStatus;
import com.mybudget.server.modules.project.Project;
import com.mybudget.server.modules.project.ProjectAttendance;
import com.mybudget.server.modules.project.ProjectWorker;
import com.mybudget.server.modules.project.WorkerInvite;
import com.mybudget.server.repositories.*;
import com.mybudget.server.util.UserUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;

// Phase 5B: a worker of a project gets his own view in MyBudget.
// The owner invites him with a WhatsApp link; the worker accepts with his account (new or the one
// he already has) and then reads, in "My work", his days, wage, payments and balance. Read only.
@Service
@RequiredArgsConstructor
public class WorkerAccountService {
    private final ProjectRepository projectRepository;
    private final WorkerInviteRepository inviteRepository;
    private final ProjectAttendanceRepository attendanceRepository;
    private final ExpenseRepository expenseRepository;
    private final UserUtils userUtils;
    private final ProjectMessageRepository messageRepository;

    // ---------- the owner ----------

    // a new link for the worker; an older one of the same worker stops working
    public WorkerInviteResponse invite(String projectId, String workerId) {
        User owner = userUtils.getCurrentAuthenticatedUser();
        Project project = owned(projectId, owner);
        if (project.getStatus() == ProjectStatus.CLOSED) throw new IllegalArgumentException("The project is closed");
        workerOf(project, workerId);
        inviteRepository.deleteByUserAndProjectIdAndWorkerId(owner, projectId, workerId);
        String raw = WorkerInviteRules.newRawToken();
        Instant now = Instant.now();
        WorkerInvite invite = new WorkerInvite();
        invite.setUser(owner);
        invite.setProjectId(projectId);
        invite.setWorkerId(workerId);
        invite.setTokenHash(WorkerInviteRules.hash(raw));
        invite.setCreatedAt(now);
        invite.setExpiresAt(now.plus(WorkerInviteRules.VALID_FOR));
        inviteRepository.save(invite);
        return new WorkerInviteResponse(raw, invite.getExpiresAt());
    }

    // the worker loses his view; his days and payments stay
    public void unlink(String projectId, String workerId) {
        User owner = userUtils.getCurrentAuthenticatedUser();
        Project project = owned(projectId, owner);
        ProjectWorker worker = workerOf(project, workerId);
        worker.setUserId(null);
        worker.setLinkedAt(null);
        projectRepository.save(project);
        inviteRepository.deleteByUserAndProjectIdAndWorkerId(owner, projectId, workerId);
    }

    // ---------- the invited person ----------

    public WorkerInviteInfo inviteInfo(String token) {
        User me = userUtils.getCurrentAuthenticatedUser();
        Invited invited = invited(token, me);
        return new WorkerInviteInfo(ownerName(invited.project), invited.project.getName(), invited.worker.getName());
    }

    public List<MyWork> accept(String token) {
        User me = userUtils.getCurrentAuthenticatedUser();
        Invited invited = invited(token, me);
        if (invited.worker.getUserId() == null) {
            invited.worker.setUserId(me.getId());
            invited.worker.setLinkedAt(LocalDateTime.now());
            projectRepository.save(invited.project);
        }
        invited.invite.setUsedAt(Instant.now());
        inviteRepository.save(invited.invite);
        return myWork(me);
    }

    // ---------- "My work" ----------

    public List<MyWork> myWork() {
        return myWork(userUtils.getCurrentAuthenticatedUser());
    }

    // his days in one project; month "2026-12" = only that month
    public List<AttendanceResponse> attendance(String projectId, String workerId, String month) {
        User me = userUtils.getCurrentAuthenticatedUser();
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Not found"));
        ProjectWorker worker = mine(project, workerId, me);
        YearMonth only = month == null || month.isBlank() ? null : YearMonth.parse(month.trim());
        return attendanceRepository
                .findByUserAndProjectIdAndWorkerIdOrderByDateAsc(project.getUser(), projectId, worker.getId()).stream()
                .filter(a -> only == null || YearMonth.from(a.getDate()).equals(only))
                .map(a -> new AttendanceResponse(a.getId(), a.getWorkerId(), a.getDate(), a.getStatus(), a.isPaid()))
                .toList();
    }

    private List<MyWork> myWork(User me) {
        return projectRepository.findByWorkerUserId(me.getId()).stream()
                .flatMap(p -> p.getWorkers().stream()
                        .filter(w -> me.getId().equals(w.getUserId()))
                        .map(w -> view(p, w)))
                .sorted(Comparator.comparing(MyWork::projectClosed).thenComparing(MyWork::projectName,
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .toList();
    }

    private MyWork view(Project project, ProjectWorker worker) {
        User owner = project.getUser();
        List<ProjectAttendance> days = attendanceRepository
                .findByUserAndProjectIdAndWorkerIdOrderByDateAsc(owner, project.getId(), worker.getId());
        List<Expense> paid = expenseRepository.findAllByUserAndProjectId(owner, project.getId()).stream()
                .filter(e -> worker.getId().equals(e.getWorkerId()) && !Boolean.TRUE.equals(e.getCancelled()))
                .sorted(Comparator.comparing(Expense::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())).reversed())
                .toList();
        var balance = WorkerWages.of(worker,
                days.stream().map(a -> new WorkerWages.Day(a.getWorkerId(), a.getDate(), a.isPaid())).toList(),
                paid.stream().map(e -> new WorkerWages.Payment(e.getWorkerId(), settledCurrency(e), settled(e), false)).toList(),
                WorkerRules.today());
        List<MyWork.Payment> payments = paid.stream()
                .map(e -> new MyWork.Payment(e.getCreatedAt() == null ? null : e.getCreatedAt().toLocalDate(),
                        e.getAmount(), e.getCurrency(), settled(e), settledCurrency(e)))
                .map(e -> new MyWork.Payment(e.getId(), e.getCreatedAt() == null ? null : e.getCreatedAt().toLocalDate(),
                .toList();
        MyWork.Worker terms = new MyWork.Worker(worker.getId(), worker.getName(), worker.getPayType(), worker.getCurrency(),
                worker.getRate(), worker.getWorkDaysPerMonth(), worker.getStartDate(), worker.getEndDate(),
                worker.getJobs() == null ? List.of() : worker.getJobs());
        return new MyWork(project.getStatus() == ProjectStatus.CLOSED, terms, balance, payments,
                messageRepository.countByUserAndProjectIdAndWorkerIdAndFromWorkerAndReadFalse(
                        owner, project.getId(), worker.getId(), false));
    }

    private static double settled(Expense e) {
        return e.getSettledAmount() == null ? e.getAmount() : e.getSettledAmount();
    }

    private static String settledCurrency(Expense e) {
        return e.getSettledCurrency() == null ? e.getCurrency() : e.getSettledCurrency();
    }

    // ---------- helpers ----------

    private record Invited(WorkerInvite invite, Project project, ProjectWorker worker) {
    }

    // the invitation, checked: 404 unknown / used / expired, 400 the owner's own link,
    // 409 the worker already uses another account
    private Invited invited(String token, User me) {
        WorkerInvite invite = inviteRepository.findByTokenHash(WorkerInviteRules.hash(token)).orElse(null);
        Project project = invite == null ? null : projectRepository.findById(invite.getProjectId()).orElse(null);
        ProjectWorker worker = project == null || project.getWorkers() == null ? null : project.getWorkers().stream()
                .filter(w -> w.getId().equals(invite.getWorkerId())).findFirst().orElse(null);
        String ownerId = project == null || project.getUser() == null ? null : project.getUser().getId();
        switch (WorkerInviteRules.check(invite, worker, ownerId, me.getId(), Instant.now())) {
            case INVALID -> throw new ResourceNotFoundException("The invitation is not valid any more");
            case OWN_PROJECT -> throw new IllegalArgumentException("This is your own project");
            case LINKED_TO_OTHER -> throw new ConflictException("This worker already uses another account");
            default -> {
                return new Invited(invite, project, worker);
            }
        }
    }

    private Project owned(String id, User user) {
        return projectRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
    }

    private static ProjectWorker workerOf(Project project, String workerId) {
        return (project.getWorkers() == null ? List.<ProjectWorker>of() : project.getWorkers()).stream()
                .filter(w -> w.getId().equals(workerId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Worker not found"));
    }

    // the worker of this project that is this account, or 404 (never say the project exists)
    private static ProjectWorker mine(Project project, String workerId, User me) {
        return (project.getWorkers() == null ? List.<ProjectWorker>of() : project.getWorkers()).stream()
                .filter(w -> w.getId().equals(workerId) && me.getId().equals(w.getUserId())).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Not found"));
    }

    private static String ownerName(Project project) {
        User owner = project.getUser();
        if (owner == null) return "";
        String first = owner.getFirstName() == null ? "" : owner.getFirstName().trim();
        String last = owner.getLastName() == null ? "" : owner.getLastName().trim();
        return (first + " " + last).trim();
    }
}