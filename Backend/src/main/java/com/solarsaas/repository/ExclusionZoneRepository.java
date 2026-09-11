package com.solarsaas.repository;

import com.solarsaas.entity.ExclusionZone;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ExclusionZoneRepository extends JpaRepository<ExclusionZone, UUID> {
    List<ExclusionZone> findByProjectId(UUID projectId);
    void deleteByIdAndProjectId(UUID id, UUID projectId);
}
