package com.mybudget.server.repositories;

import com.mybudget.server.modules.User;
import com.mybudget.server.modules.project.ProjectSettlement;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectSettlementRepository extends MongoRepository<ProjectSettlement, String> {
    List<ProjectSettlement> findByUser(User user);
    List<ProjectSettlement> findByUserAndProjectIdOrderByDateDesc(User user, String projectId);
    Optional<ProjectSettlement> findByIdAndUser(String id, User user);
    long countByUserAndProjectId(User user, String projectId);
}
