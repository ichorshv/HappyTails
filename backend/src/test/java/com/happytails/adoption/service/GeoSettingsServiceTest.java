package com.happytails.adoption.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.happytails.adoption.dto.GeoSettingsDto;
import com.happytails.adoption.entity.GeoSettings;
import com.happytails.adoption.repository.GeoSettingsRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GeoSettingsServiceTest {

    @Mock private GeoSettingsRepository geoSettingsRepository;

    private GeoSettingsService service;

    @BeforeEach
    void setUp() {
        service = new GeoSettingsService(geoSettingsRepository);
    }

    @Test
    @DisplayName("The settings are returned with the municipalities sorted")
    void returnsTheSettings() {
        givenSettings(new GeoSettings(1L, 42.6977, 23.3219, 50, Set.of("Столична", "Божурище")));

        GeoSettingsDto result = service.get();

        assertEquals(42.6977, result.shelterLat());
        assertEquals(23.3219, result.shelterLon());
        assertEquals(50.0, result.maxDistanceKm());
        assertEquals(List.of("Божурище", "Столична"), result.allowedMunicipalities());
    }

    @Test
    @DisplayName("An update changes all values, trims the names and saves repeated names once")
    void updatesTheSettings() {
        GeoSettings settings = new GeoSettings(1L, 42.6977, 23.3219, 50, Set.of("Столична"));
        givenSettings(settings);
        when(geoSettingsRepository.save(any(GeoSettings.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        GeoSettingsDto result =
                service.update(
                        new GeoSettingsDto(
                                42.1354, 24.7453, 80.0, List.of(" Пловдив ", "Марица", "Пловдив", "Марица")));

        verify(geoSettingsRepository).save(settings);
        assertEquals(42.1354, settings.getShelterLat());
        assertEquals(24.7453, settings.getShelterLon());
        assertEquals(80.0, settings.getMaxDistanceKm());
        assertEquals(List.of("Марица", "Пловдив"), result.allowedMunicipalities());
    }

    @Test
    @DisplayName("An update with an empty list removes all allowed municipalities")
    void updateCanClearTheMunicipalities() {
        givenSettings(new GeoSettings(1L, 42.6977, 23.3219, 50, Set.of("Столична")));
        when(geoSettingsRepository.save(any(GeoSettings.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        GeoSettingsDto result = service.update(new GeoSettingsDto(42.6977, 23.3219, 50.0, List.of()));

        assertEquals(List.of(), result.allowedMunicipalities());
    }

    @Test
    @DisplayName("A missing settings row is a configuration error")
    void missingRowFails() {
        when(geoSettingsRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class, () -> service.get());
        assertThrows(
                IllegalStateException.class,
                () -> service.update(new GeoSettingsDto(42.0, 23.0, 50.0, List.of())));
    }

    private void givenSettings(GeoSettings settings) {
        when(geoSettingsRepository.findById(1L)).thenReturn(Optional.of(settings));
    }
}