package com.mybudget.server.repositories;

import com.mybudget.server.modules.project.Project;
import com.mybudget.server.modules.User;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends MongoRepository<Project, String> {
    List<Project> findByUserOrderByCreatedAtDesc(User user);
    Optional<Project> findByIdAndUser(String id, User user);
    long countByUser(User user);
}