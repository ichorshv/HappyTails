package com.happytails.adoption.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Settings of the distance rule, used both as the request and as the response of
 * /api/admin/geo-settings (docs/api/applications.md, section 3).
 */
public record GeoSettingsDto(
        @NotNull @DecimalMin("-90") @DecimalMax("90") Double shelterLat,
        @NotNull @DecimalMin("-180") @DecimalMax("180") Double shelterLon,
        @NotNull @DecimalMin(value = "0", inclusive = false) @DecimalMax("20000") Double maxDistanceKm,
        @NotNull @Size(max = 100) List<@NotBlank @Size(max = 100) String> allowedMunicipalities) {}