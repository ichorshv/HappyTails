package com.happytails.adoption.controller;

import com.happytails.adoption.dto.StaffApplicationDetailsResponse;
import com.happytails.adoption.service.StaffApplicationQueryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * One application with the questionnaire answers (docs/api/applications.md, section 2). Staff and
 * admin only: the rule for /api/admin/** is in SecurityConfig.
 */
@RestController
@RequestMapping("/api/admin/applications")
public class AdminApplicationController {

    private final StaffApplicationQueryService queryService;

    public AdminApplicationController(StaffApplicationQueryService queryService) {
        this.queryService = queryService;
    }

    @GetMapping("/{id}")
    public StaffApplicationDetailsResponse getOne(@PathVariable Long id) {
        return queryService.details(id);
    }
}