package com.solarsaas.controller;

import com.solarsaas.dto.YieldResponse;
import com.solarsaas.model.User;
import com.solarsaas.service.YieldService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/projects/{projectId}/yield")
@RequiredArgsConstructor
public class YieldController {

    private final YieldService yieldService;

    private UUID getAuthenticatedOrgId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof User user)) {
            throw new IllegalStateException("User authentication session invalid or unauthenticated.");
        }
        if (user.getOrganization() == null) {
            throw new IllegalStateException("Authenticated user is not assigned to an organization.");
        }
        return user.getOrganization().getId();
    }

    @GetMapping
    public ResponseEntity<YieldResponse> getProjectYield(@PathVariable UUID projectId) {
        UUID orgId = getAuthenticatedOrgId();
        YieldResponse response = yieldService.calculateProjectYield(projectId, orgId);
        return ResponseEntity.ok(response);
    }
}
