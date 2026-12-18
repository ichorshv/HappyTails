package com.happytails.adoption.controller;

import com.happytails.adoption.dto.WalkSettingsDto;
import com.happytails.adoption.service.WalkSettingsService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Settings of the walks, ADMIN only (see SecurityConfig and docs/api/walks.md, section 6). */
@RestController
@RequestMapping("/api/admin/walk-settings")
public class AdminWalkSettingsController {

  private final WalkSettingsService walkSettingsService;

  public AdminWalkSettingsController(WalkSettingsService walkSettingsService) {
    this.walkSettingsService = walkSettingsService;
  }

  @GetMapping
  public WalkSettingsDto get() {
    return walkSettingsService.get();
  }

  @PutMapping
  public WalkSettingsDto update(@Valid @RequestBody WalkSettingsDto body) {
    return walkSettingsService.update(body);
  }
}
