package com.solarsaas.repository;

import com.solarsaas.model.LayoutConfiguration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LayoutConfigurationRepository extends JpaRepository<LayoutConfiguration, UUID> {
    List<LayoutConfiguration> findByProjectIdOrderByCreatedAtDesc(UUID projectId);
    Optional<LayoutConfiguration> findFirstByProjectIdOrderByCreatedAtDesc(UUID projectId);
}
