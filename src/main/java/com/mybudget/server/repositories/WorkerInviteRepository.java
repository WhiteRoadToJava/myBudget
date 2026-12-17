package com.mybudget.server.repositories;

import com.mybudget.server.modules.User;
import com.mybudget.server.modules.project.WorkerInvite;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface WorkerInviteRepository extends MongoRepository<WorkerInvite, String> {
    Optional<WorkerInvite> findByTokenHash(String tokenHash);
    void deleteByUserAndProjectIdAndWorkerId(User user, String projectId, String workerId);
    void deleteByUserAndProjectId(User user, String projectId);
}