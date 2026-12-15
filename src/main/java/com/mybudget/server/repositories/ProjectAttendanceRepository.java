package com.mybudget.server.repositories;

import com.mybudget.server.modules.User;
import com.mybudget.server.modules.project.ProjectAttendance;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ProjectAttendanceRepository extends MongoRepository<ProjectAttendance, String> {
    List<ProjectAttendance> findByUserAndProjectId(User user, String projectId);
    List<ProjectAttendance> findByUserAndProjectIdAndWorkerIdOrderByDateAsc(User user, String projectId, String workerId);
    Optional<ProjectAttendance> findByUserAndProjectIdAndWorkerIdAndDate(User user, String projectId, String workerId, LocalDate date);
    Optional<ProjectAttendance> findByIdAndUser(String id, User user);
    long countByUserAndProjectId(User user, String projectId);
    void deleteByUserAndProjectId(User user, String projectId);
}