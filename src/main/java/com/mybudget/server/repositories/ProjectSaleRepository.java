package com.mybudget.server.repositories;

import com.mybudget.server.modules.project.ProjectSale;
import com.mybudget.server.modules.User;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectSaleRepository extends MongoRepository<ProjectSale, String> {
    List<ProjectSale> findByUser(User user);
    List<ProjectSale> findByUserAndProjectIdOrderByDateDesc(User user, String projectId);
    Optional<ProjectSale> findByIdAndUser(String id, User user);
    long countByUserAndProjectId(User user, String projectId);
}