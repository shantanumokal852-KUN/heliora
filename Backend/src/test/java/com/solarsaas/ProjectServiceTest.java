package com.solarsaas;

import com.solarsaas.dto.CreateProjectRequest;
import com.solarsaas.dto.ProjectResponse;
import com.solarsaas.model.Organization;
import com.solarsaas.model.Project;
import com.solarsaas.model.ProjectBoundary;
import com.solarsaas.repository.OrganizationRepository;
import com.solarsaas.repository.ProjectBoundaryRepository;
import com.solarsaas.repository.ProjectRepository;
import com.solarsaas.service.BoundaryService;
import com.solarsaas.service.ProjectService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ProjectServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectBoundaryRepository projectBoundaryRepository;

    @Mock
    private OrganizationRepository organizationRepository;

    @InjectMocks
    private ProjectService projectService;

    private BoundaryService boundaryService;

    private UUID orgId;
    private UUID projectId;
    private Organization organization;
    private Project project;

    @BeforeEach
    void setUp() {
        boundaryService = new BoundaryService(projectRepository, projectBoundaryRepository, projectService);

        orgId = UUID.randomUUID();
        projectId = UUID.randomUUID();

        organization = Organization.builder()
                .id(orgId)
                .name("Solar Corp")
                .build();

        project = Project.builder()
                .id(projectId)
                .name("Test Solar Park")
                .status("DRAFT")
                .organization(organization)
                .build();
    }

    @Test
    void createProject_WithoutLocation_SucceedsWithDefaultLocation() {
        CreateProjectRequest request = CreateProjectRequest.builder()
                .name("Alpha Solar Farm")
                .description("5MW Commercial Installation")
                .targetCapacityMw(5.0)
                .location(null)
                .build();

        when(organizationRepository.findById(orgId)).thenReturn(Optional.of(organization));
        when(projectRepository.save(any(Project.class))).thenAnswer(invocation -> {
            Project p = invocation.getArgument(0);
            p.setId(projectId);
            return p;
        });

        ProjectResponse response = projectService.createProject(request, orgId);

        assertNotNull(response);
        assertEquals("Alpha Solar Farm", response.getName());
        assertEquals("Unspecified", response.getLocation());
        verify(projectRepository).save(any(Project.class));
    }

    @Test
    void uploadBoundary_CalculatesPositiveAreaInExpectedRange() {
        String sampleGeoJson = "{\"type\":\"Polygon\",\"coordinates\":[[[73.0,18.7],[73.001,18.7],[73.001,18.701],[73.0,18.701],[73.0,18.7]]]}";

        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(projectBoundaryRepository.findByProjectId(projectId)).thenReturn(Optional.empty());
        when(projectBoundaryRepository.save(any(ProjectBoundary.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProjectResponse response = boundaryService.uploadBoundary(projectId, sampleGeoJson, orgId);

        assertNotNull(response);
        assertNotNull(response.getUsableAreaSqm());
        assertTrue(response.getUsableAreaSqm() > 11000.0, "Usable area should be > 11,000 m²");
        assertTrue(response.getUsableAreaSqm() < 13000.0, "Usable area should be < 13,000 m²");
        assertNotNull(response.getBoundaryGeoJson());
    }
}
