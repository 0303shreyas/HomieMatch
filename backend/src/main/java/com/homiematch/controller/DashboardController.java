package com.homiematch.controller;

import com.homiematch.dto.dashboard.AdminDashboardResponse;
import com.homiematch.dto.dashboard.OwnerDashboardResponse;
import com.homiematch.dto.dashboard.TenantDashboardResponse;
import com.homiematch.security.CustomUserPrincipal;
import com.homiematch.service.DashboardService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboards", description = "Role-specific dashboards and analytics (module 9)")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/tenant")
    public ResponseEntity<TenantDashboardResponse> tenant(@AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(dashboardService.tenantDashboard(principal.getUser()));
    }

    @GetMapping("/owner")
    public ResponseEntity<OwnerDashboardResponse> owner(@AuthenticationPrincipal CustomUserPrincipal principal) {
        return ResponseEntity.ok(dashboardService.ownerDashboard(principal.getUser()));
    }

    @GetMapping("/admin")
    public ResponseEntity<AdminDashboardResponse> admin() {
        return ResponseEntity.ok(dashboardService.adminDashboard());
    }
}
