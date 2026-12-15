package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.AttendanceRequest;
import com.mybudget.server.dto.project.AttendanceResponse;
import com.mybudget.server.exeptions.ResourceNotFoundException;
import com.mybudget.server.modules.User;
import com.mybudget.server.modules.enums.ProjectStatus;
import com.mybudget.server.modules.project.Project;
import com.mybudget.server.modules.project.ProjectAttendance;
import com.mybudget.server.modules.project.ProjectWorker;
import com.mybudget.server.repositories.ProjectAttendanceRepository;
import com.mybudget.server.repositories.ProjectRepository;
import com.mybudget.server.util.Quotas;
import com.mybudget.server.util.UserUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;

// The days of the workers of a project: present, absent or leave, and whether each day
// counts toward the wage. They move no money, so they change freely while the project is open.
@Service
@RequiredArgsConstructor
public class ProjectAttendanceService {
    private final ProjectRepository projectRepository;
    private final ProjectAttendanceRepository attendanceRepository;
    private final UserUtils userUtils;

    // one worker's days, oldest first; month "2026-12" = only that month
    public List<AttendanceResponse> list(String projectId, String workerId, String month) {
        User user = userUtils.getCurrentAuthenticatedUser();
        owned(projectId, user);
        YearMonth only = month == null || month.isBlank() ? null : YearMonth.parse(month.trim());
        return attendanceRepository.findByUserAndProjectIdAndWorkerIdOrderByDateAsc(user, projectId, workerId).stream()
                .filter(a -> only == null || YearMonth.from(a.getDate()).equals(only))
                .sorted(Comparator.comparing(ProjectAttendance::getDate))
                .map(ProjectAttendanceService::toResponse)
                .toList();
    }

    // saves one day; the same worker and day again replaces it
    public AttendanceResponse save(String projectId, AttendanceRequest request) {
        User user = userUtils.getCurrentAuthenticatedUser();
        Project project = open(projectId, user);
        ProjectWorker worker = project.getWorkers() == null ? null : project.getWorkers().stream()
                .filter(w -> w.getId().equals(request.getWorkerId())).findFirst().orElse(null);
        if (worker == null) throw new IllegalArgumentException("Unknown worker");
        WorkerRules.Day day = WorkerRules.day(request, worker, LocalDate.now());
        ProjectAttendance row = attendanceRepository
                .findByUserAndProjectIdAndWorkerIdAndDate(user, projectId, worker.getId(), request.getDate())
                .orElse(null);
        if (row == null) {
            Quotas.checkRoom("attendance", attendanceRepository.countByUserAndProjectId(user, projectId), WorkerRules.MAX_ATTENDANCE);
            row = new ProjectAttendance();
            row.setUser(user);
            row.setProjectId(projectId);
            row.setWorkerId(worker.getId());
            row.setDate(request.getDate());
        }
        row.setStatus(day.status());
        row.setPaid(day.paid());
        return toResponse(attendanceRepository.save(row));
    }

    public void delete(String projectId, String attendanceId) {
        User user = userUtils.getCurrentAuthenticatedUser();
        open(projectId, user);
        ProjectAttendance row = attendanceRepository.findByIdAndUser(attendanceId, user)
                .filter(a -> projectId.equals(a.getProjectId()))
                .orElseThrow(() -> new ResourceNotFoundException("Day not found"));
        attendanceRepository.delete(row);
    }

    private Project owned(String id, User user) {
        return projectRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
    }

    private Project open(String id, User user) {
        Project project = owned(id, user);
        if (project.getStatus() == ProjectStatus.CLOSED) throw new IllegalArgumentException("The project is closed");
        return project;
    }

    private static AttendanceResponse toResponse(ProjectAttendance a) {
        return new AttendanceResponse(a.getId(), a.getWorkerId(), a.getDate(), a.getStatus(), a.isPaid());
    }
}