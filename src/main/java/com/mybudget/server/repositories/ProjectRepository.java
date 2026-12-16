package com.mybudget.server.repositories;

import com.mybudget.server.modules.project.Project;
import com.mybudget.server.modules.User;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends MongoRepository<Project, String> {
    List<Project> findByUserOrderByCreatedAtDesc(User user);
    Optional<Project> findByIdAndUser(String id, User user);
    long countByUser(User user);
    // the projects where this account is a worker (phase 5B)
    @Query("{ 'workers.userId': ?0 }")
    List<Project> findByWorkerUserId(String userId);
}