package com.solarsaas.repository;

import com.solarsaas.model.ProjectBoundary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProjectBoundaryRepository extends JpaRepository<ProjectBoundary, UUID> {
    Optional<ProjectBoundary> findByProjectId(UUID projectId);
}
