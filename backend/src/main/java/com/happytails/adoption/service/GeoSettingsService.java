package com.happytails.adoption.service;

import com.happytails.adoption.dto.GeoSettingsDto;
import com.happytails.adoption.entity.GeoSettings;
import com.happytails.adoption.repository.GeoSettingsRepository;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads and changes the settings of the distance rule (the admin screen). */
@Service
public class GeoSettingsService {

    private static final long SETTINGS_ID = 1L;

    private final GeoSettingsRepository geoSettingsRepository;

    public GeoSettingsService(GeoSettingsRepository geoSettingsRepository) {
        this.geoSettingsRepository = geoSettingsRepository;
    }

    @Transactional(readOnly = true)
    public GeoSettingsDto get() {
        return toDto(load());
    }

    /**
     * Saves new settings. Municipality names are trimmed and repeated names are saved once. The new
     * settings apply to the next application, because the rule reads them on every check.
     */
    @Transactional
    public GeoSettingsDto update(GeoSettingsDto request) {
        GeoSettings settings = load();
        settings.setShelterLat(request.shelterLat());
        settings.setShelterLon(request.shelterLon());
        settings.setMaxDistanceKm(request.maxDistanceKm());

        Set<String> municipalities = new LinkedHashSet<>();
        for (String municipality : request.allowedMunicipalities()) {
            municipalities.add(municipality.trim());
        }
        settings.setAllowedMunicipalities(municipalities);

        return toDto(geoSettingsRepository.save(settings));
    }

    private GeoSettings load() {
        return geoSettingsRepository
                .findById(SETTINGS_ID)
                .orElseThrow(() -> new IllegalStateException("The distance settings row is missing."));
    }

    // The municipalities are sorted, so the answer does not change its order between calls.
    private GeoSettingsDto toDto(GeoSettings settings) {
        return new GeoSettingsDto(
                settings.getShelterLat(),
                settings.getShelterLon(),
                settings.getMaxDistanceKm(),
                settings.getAllowedMunicipalities().stream().sorted().toList());
    }
}