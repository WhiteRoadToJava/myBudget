package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.MessageRequest;
import com.mybudget.server.dto.project.MessageResponse;
import com.mybudget.server.dto.project.WorkerInbox;
import com.mybudget.server.exeptions.ConflictException;
import com.mybudget.server.exeptions.ResourceNotFoundException;
import com.mybudget.server.modules.User;
import com.mybudget.server.modules.enums.NotificationType;
import com.mybudget.server.modules.project.Project;
import com.mybudget.server.modules.project.ProjectMessage;
import com.mybudget.server.modules.project.ProjectWorker;
import com.mybudget.server.repositories.ExpenseRepository;
import com.mybudget.server.repositories.ProjectMessageRepository;
import com.mybudget.server.repositories.ProjectRepository;
import com.mybudget.server.repositories.UserRepository;
import com.mybudget.server.services.notification.NotificationService;
import com.mybudget.server.util.UserUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

// Phase 5B part B: messages between a project's worker and its owner, one thread per worker.
// The worker writes from "My work" (a message, or an objection about a day or a payment);
// the owner answers from the project page and marks objections resolved. Each side gets a
// notification (at most one of each kind per thread and day) and sees what it has not read.
@Service
@RequiredArgsConstructor
public class ProjectMessageService {
    private final ProjectRepository projectRepository;
    private final ProjectMessageRepository messageRepository;
    private final ExpenseRepository expenseRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final UserUtils userUtils;

    // ---------- the worker ----------

    // his thread with the project; the owner's messages become read
    public List<MessageResponse> workerThread(String projectId, String workerId) {
        Mine mine = mine(projectId, workerId);
        return thread(mine.project.getUser(), projectId, workerId, false);
    }

    public MessageResponse workerSend(String projectId, String workerId, MessageRequest request) {
        Mine mine = mine(projectId, workerId);
        User owner = mine.project.getUser();
        MessageRules.Checked checked = MessageRules.check(request, true, WorkerRules.today());
        Instant dayStart = WorkerRules.today().atStartOfDay(WorkerRules.ZONE).toInstant();
        if (messageRepository.countByUserAndProjectIdAndWorkerIdAndFromWorkerAndCreatedAtAfter(
                owner, projectId, workerId, true, dayStart) >= MessageRules.DAILY_LIMIT) {
            throw new ConflictException("Too many messages today");
        }
        if ("PAYMENT".equals(checked.aboutType())) {
            boolean his = expenseRepository.findAllByUserAndProjectId(owner, projectId).stream()
                    .anyMatch(e -> e.getId().equals(checked.aboutPaymentId()) && workerId.equals(e.getWorkerId()));
            if (!his) throw new IllegalArgumentException("Unknown payment");
        }
        ProjectMessage saved = messageRepository.save(message(owner, projectId, workerId, true, checked));
        notificationService.notify(owner,
                "OBJECTION".equals(checked.kind()) ? NotificationType.WORKER_OBJECTION : NotificationType.WORKER_MESSAGE,
                projectId + ":" + workerId,
                Map.of("name", mine.worker.getName(), "project", mine.project.getName()),
                "/user/projects/" + projectId + "?messages=" + workerId);
        return toResponse(saved);
    }

    // how many messages of the owner he has not read, per project and worker
    public long workerUnread(User owner, String projectId, String workerId) {
        return messageRepository.countByUserAndProjectIdAndWorkerIdAndFromWorkerAndReadFalse(owner, projectId, workerId, false);
    }

    // ---------- the owner ----------

    // the thread with one worker; the worker's messages become read
    public List<MessageResponse> ownerThread(String projectId, String workerId) {
        User owner = userUtils.getCurrentAuthenticatedUser();
        Project project = owned(projectId, owner);
        workerOf(project, workerId);
        return thread(owner, projectId, workerId, true);
    }

    public MessageResponse ownerSend(String projectId, String workerId, MessageRequest request) {
        User owner = userUtils.getCurrentAuthenticatedUser();
        Project project = owned(projectId, owner);
        ProjectWorker worker = workerOf(project, workerId);
        MessageRules.Checked checked = MessageRules.check(request, false, WorkerRules.today());
        ProjectMessage saved = messageRepository.save(message(owner, projectId, workerId, false, checked));
        tellWorker(worker, project, NotificationType.PROJECT_REPLY);
        return toResponse(saved);
    }

    // an objection is resolved; the owner may answer in the same step
    public List<MessageResponse> resolve(String projectId, String workerId, String messageId, String text) {
        User owner = userUtils.getCurrentAuthenticatedUser();
        Project project = owned(projectId, owner);
        ProjectWorker worker = workerOf(project, workerId);
        ProjectMessage objection = messageRepository.findByIdAndUser(messageId, owner)
                .filter(m -> projectId.equals(m.getProjectId()) && workerId.equals(m.getWorkerId())
                        && "OBJECTION".equals(m.getKind()))
                .orElseThrow(() -> new ResourceNotFoundException("Objection not found"));
        objection.setStatus("RESOLVED");
        objection.setRead(true);
        messageRepository.save(objection);
        if (text != null && !text.isBlank()) {
            MessageRules.Checked answer = new MessageRules.Checked(MessageRules.text(text), "MESSAGE", null, null, null);
            messageRepository.save(message(owner, projectId, workerId, false, answer));
        }
        tellWorker(worker, project, NotificationType.OBJECTION_RESOLVED);
        return thread(owner, projectId, workerId, true);
    }

    // for the workers table: unread messages and open objections of each worker
    public List<WorkerInbox> inbox(String projectId) {
        User owner = userUtils.getCurrentAuthenticatedUser();
        owned(projectId, owner);
        Map<String, List<ProjectMessage>> byWorker = messageRepository.findByUserAndProjectId(owner, projectId).stream()
                .filter(ProjectMessage::isFromWorker)
                .collect(java.util.stream.Collectors.groupingBy(ProjectMessage::getWorkerId));
        return byWorker.entrySet().stream()
                .map(e -> new WorkerInbox(e.getKey(),
                        e.getValue().stream().filter(m -> !m.isRead()).count(),
                        e.getValue().stream().filter(m -> "OPEN".equals(m.getStatus())).count()))
                .filter(i -> i.unread() > 0 || i.openObjections() > 0)
                .toList();
    }

    // ---------- helpers ----------

    // the thread, oldest first; the messages of the other side become read
    private List<MessageResponse> thread(User owner, String projectId, String workerId, boolean readerIsOwner) {
        List<ProjectMessage> messages = messageRepository
                .findByUserAndProjectIdAndWorkerIdOrderByCreatedAtAsc(owner, projectId, workerId);
        List<ProjectMessage> unread = messages.stream()
                .filter(m -> m.isFromWorker() == readerIsOwner && !m.isRead()).toList();
        List<MessageResponse> answer = messages.stream().map(ProjectMessageService::toResponse).toList();
        if (!unread.isEmpty()) {
            unread.forEach(m -> m.setRead(true));
            messageRepository.saveAll(unread);
        }
        return answer;
    }

    private static ProjectMessage message(User owner, String projectId, String workerId, boolean fromWorker,
                                          MessageRules.Checked checked) {
        ProjectMessage m = new ProjectMessage();
        m.setUser(owner);
        m.setProjectId(projectId);
        m.setWorkerId(workerId);
        m.setFromWorker(fromWorker);
        m.setText(checked.text());
        m.setKind(checked.kind());
        m.setAboutType(checked.aboutType());
        m.setAboutDate(checked.aboutDate());
        m.setAboutPaymentId(checked.aboutPaymentId());
        m.setStatus("OBJECTION".equals(checked.kind()) ? "OPEN" : null);
        m.setCreatedAt(Instant.now());
        return m;
    }

    // the worker hears about it only when he uses the app
    private void tellWorker(ProjectWorker worker, Project project, NotificationType type) {
        if (worker.getUserId() == null) return;
        userRepository.findById(worker.getUserId()).ifPresent(user -> notificationService.notify(user, type,
                project.getId() + ":" + worker.getId(), Map.of("project", project.getName()), "/user/work"));
    }

    private record Mine(Project project, ProjectWorker worker) {
    }

    // the worker of this project that is the signed-in account, or 404
    private Mine mine(String projectId, String workerId) {
        User me = userUtils.getCurrentAuthenticatedUser();
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Not found"));
        ProjectWorker worker = (project.getWorkers() == null ? List.<ProjectWorker>of() : project.getWorkers()).stream()
                .filter(w -> w.getId().equals(workerId) && me.getId().equals(w.getUserId())).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Not found"));
        return new Mine(project, worker);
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

    private static MessageResponse toResponse(ProjectMessage m) {
        return new MessageResponse(m.getId(), m.isFromWorker(), m.getText(), m.getKind(), m.getAboutType(),
                m.getAboutDate(), m.getAboutPaymentId(), m.getStatus(), m.getCreatedAt(), m.isRead());
    }
}