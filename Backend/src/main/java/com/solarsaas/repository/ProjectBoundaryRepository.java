package com.solarsaas.repository;

import com.solarsaas.model.ProjectBoundary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProjectBoundaryRepository extends JpaRepository<ProjectBoundary, UUID> {
    Optional<ProjectBoundary> findByProjectId(UUID projectId);

    @Query(value = "SELECT ST_Area(ST_Transform(ST_SetSRID(ST_MakeValid(ST_GeomFromGeoJSON(:geoJson)), 4326), 3857))", nativeQuery = true)
    Double calculateAreaFromGeoJson(@Param("geoJson") String geoJson);
}
