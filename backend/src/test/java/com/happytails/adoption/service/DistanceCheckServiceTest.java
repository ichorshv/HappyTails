package com.happytails.adoption.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.happytails.adoption.dto.Coordinates;
import com.happytails.adoption.entity.GeoSettings;
import com.happytails.adoption.repository.GeoSettingsRepository;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DistanceCheckServiceTest {

    private static final Coordinates SHELTER = new Coordinates(42.6977, 23.3219);
    private static final Coordinates APPLICANT = new Coordinates(42.1354, 24.7453);

    @Mock private GeoSettingsRepository geoSettingsRepository;
    @Mock private DistanceService distanceService;

    private DistanceCheckService service;

    @BeforeEach
    void setUp() {
        service = new DistanceCheckService(geoSettingsRepository, distanceService);
    }

    private void givenSettings(double maxKm, String... municipalities) {
        when(geoSettingsRepository.findById(1L))
                .thenReturn(
                        Optional.of(
                                new GeoSettings(
                                        1L, SHELTER.latitude(), SHELTER.longitude(), maxKm, Set.of(municipalities))));
    }

    private void givenDistance(double km) {
        when(distanceService.distanceKm(SHELTER, APPLICANT)).thenReturn(km);
    }

    @Test
    @DisplayName("An address within the maximum distance is accepted")
    void closeAddressIsAllowed() {
        givenSettings(50, "Столична");
        givenDistance(10);

        DistanceCheckService.Result result = service.check(APPLICANT, "Пловдив");

        assertTrue(result.allowed());
        assertEquals(10, result.distanceKm());
    }

    @Test
    @DisplayName("An address exactly at the maximum distance is accepted")
    void addressAtTheLimitIsAllowed() {
        givenSettings(50, "Столична");
        givenDistance(50);

        assertTrue(service.check(APPLICANT, "Пловдив").allowed());
    }

    @Test
    @DisplayName("A far address in a municipality that is not allowed is rejected")
    void farAddressInOtherMunicipalityIsRejected() {
        givenSettings(50, "Столична");
        givenDistance(132.5);

        DistanceCheckService.Result result = service.check(APPLICANT, "Пловдив");

        assertFalse(result.allowed());
        assertEquals(132.5, result.distanceKm());
        assertEquals(50, result.maxDistanceKm());
    }

    @Test
    @DisplayName("A far address is accepted when its municipality is allowed, ignoring case and spaces")
    void farAddressInAllowedMunicipalityIsAllowed() {
        givenSettings(50, "Столична");
        givenDistance(132.5);

        assertTrue(service.check(APPLICANT, "  столична ").allowed());
    }

    @Test
    @DisplayName("The message for a too far address names the limit")
    void tooFarMessageNamesTheLimit() {
        givenSettings(50, "Столична");
        givenDistance(132.5);

        String message = service.check(APPLICANT, "Пловдив").tooFarMessage();

        assertTrue(message.contains("до 50 km"));
    }

    @Test
    @DisplayName("Missing settings are reported as an error")
    void missingSettingsFail() {
        when(geoSettingsRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class, () -> service.check(APPLICANT, "Пловдив"));
    }
}