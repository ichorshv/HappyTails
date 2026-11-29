package com.happytails.adoption.controller;

import com.happytails.adoption.dto.GeoSettingsDto;
import com.happytails.adoption.service.GeoSettingsService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Settings of the distance rule, ADMIN only (see SecurityConfig and docs/api/applications.md). */
@RestController
@RequestMapping("/api/admin/geo-settings")
public class AdminGeoSettingsController {

    private final GeoSettingsService geoSettingsService;

    public AdminGeoSettingsController(GeoSettingsService geoSettingsService) {
        this.geoSettingsService = geoSettingsService;
    }

    @GetMapping
    public GeoSettingsDto get() {
        return geoSettingsService.get();
    }

    @PutMapping
    public GeoSettingsDto update(@Valid @RequestBody GeoSettingsDto body) {
        return geoSettingsService.update(body);
    }
}