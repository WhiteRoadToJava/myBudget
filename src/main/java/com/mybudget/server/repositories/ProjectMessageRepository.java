package com.mybudget.server.repositories;

import com.mybudget.server.modules.User;
import com.mybudget.server.modules.project.ProjectMessage;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ProjectMessageRepository extends MongoRepository<ProjectMessage, String> {
    List<ProjectMessage> findByUserAndProjectIdAndWorkerIdOrderByCreatedAtAsc(User user, String projectId, String workerId);
    List<ProjectMessage> findByUserAndProjectId(User user, String projectId);
    Optional<ProjectMessage> findByIdAndUser(String id, User user);
    long countByUserAndProjectIdAndWorkerIdAndFromWorkerAndCreatedAtAfter(User user, String projectId, String workerId,
                                                                          boolean fromWorker, Instant after);
    long countByUserAndProjectIdAndWorkerIdAndFromWorkerAndReadFalse(User user, String projectId, String workerId,
                                                                     boolean fromWorker);
    void deleteByUserAndProjectId(User user, String projectId);
}