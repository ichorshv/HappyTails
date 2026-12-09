package com.happytails.adoption.service;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlMatching;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.happytails.adoption.config.GeocodingConfig;
import com.happytails.adoption.config.GeocodingProperties;
import com.happytails.adoption.config.RoutingConfig;
import com.happytails.adoption.config.RoutingProperties;
import com.happytails.adoption.dto.Coordinates;
import com.happytails.adoption.entity.GeoSettings;
import com.happytails.adoption.repository.GeoSettingsRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/**
 * Tests the whole distance rule over real HTTP: the address is found by Nominatim, the distance
 * comes from OSRM and {@link DistanceCheckService} decides. Both services are played by one
 * WireMock server. Only the settings repository is a mock.
 */
class GeoRuleWireMockTest {

  private static final String USER_AGENT = "HappyTails/1.0 (test)";
  private static final Duration TIMEOUT = Duration.ofSeconds(1);
  private static final Coordinates SHELTER = new Coordinates(42.6977, 23.3219);
  private static final String ADDRESS = "ул. Христо Ботев 3, Божурище";

  @RegisterExtension
  static WireMockExtension wireMock =
      WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

  private void givenAddressFoundAt(double lat, double lon) {
    wireMock.stubFor(
        get(urlPathEqualTo("/search"))
            .willReturn(
                aResponse()
                    .withHeader("Content-Type", "application/json")
                    .withBody("[{\"lat\":\"" + lat + "\",\"lon\":\"" + lon + "\"}]")));
  }

  private void givenRoadDistanceMetres(int metres) {
    wireMock.stubFor(
        get(urlMatching("/route/v1/driving/.*"))
            .willReturn(
                aResponse()
                    .withHeader("Content-Type", "application/json")
                    .withBody("{\"code\":\"Ok\",\"routes\":[{\"distance\":" + metres + "}]}")));
  }

  private DistanceCheckService.Result checkAddress(double maxKm, String municipality) {
    GeocodingService geocoder =
        new GeocodingConfig()
            .nominatimGeocodingService(
                new GeocodingProperties(
                    "nominatim", wireMock.baseUrl(), USER_AGENT, Duration.ZERO, TIMEOUT));
    RoutingService router =
        new RoutingConfig()
            .osrmRoutingService(
                new RoutingProperties("osrm", wireMock.baseUrl(), USER_AGENT, TIMEOUT));

    GeoSettingsRepository settings = mock(GeoSettingsRepository.class);
    when(settings.findById(1L))
        .thenReturn(
            Optional.of(
                new GeoSettings(
                    1L, SHELTER.latitude(), SHELTER.longitude(), maxKm, Set.of("Столична"))));
    DistanceCheckService rule = new DistanceCheckService(settings, new DistanceService(router));

    Coordinates applicant = geocoder.geocode(ADDRESS).orElseThrow();
    return rule.check(applicant, municipality);
  }

  @Test
  @DisplayName("An address within N km by road is accepted")
  void closeAddressPasses() {
    givenAddressFoundAt(42.74, 23.17);
    givenRoadDistanceMetres(12400);

    DistanceCheckService.Result result = checkAddress(50, "Божурище");

    assertThat(result.allowed()).isTrue();
    assertThat(result.distanceKm()).isCloseTo(12.4, within(0.01));
  }

  @Test
  @DisplayName("An address exactly at the limit is accepted")
  void addressAtTheLimitPasses() {
    givenAddressFoundAt(42.74, 23.17);
    givenRoadDistanceMetres(50000);

    assertThat(checkAddress(50, "Божурище").allowed()).isTrue();
  }

  @Test
  @DisplayName("An address over N km by road in another municipality is rejected")
  void farAddressIsRejected() {
    givenAddressFoundAt(42.1354, 24.7453);
    givenRoadDistanceMetres(145200);

    DistanceCheckService.Result result = checkAddress(50, "Пловдив");

    assertThat(result.allowed()).isFalse();
    assertThat(result.tooFarMessage()).contains("50 km");
  }

  @Test
  @DisplayName("A far address in an allowed municipality is accepted")
  void farAddressInAllowedMunicipalityPasses() {
    givenAddressFoundAt(42.1354, 24.7453);
    givenRoadDistanceMetres(145200);

    assertThat(checkAddress(50, "Столична").allowed()).isTrue();
  }

  @Test
  @DisplayName("When OSRM answers 500 the straight-line distance is used")
  void osrmErrorFallsBackToStraightLine() {
    givenAddressFoundAt(42.1354, 24.7453);
    wireMock.stubFor(
        get(urlMatching("/route/v1/driving/.*")).willReturn(aResponse().withStatus(500)));

    DistanceCheckService.Result result = checkAddress(50, "Пловдив");

    assertThat(result.distanceKm()).isGreaterThan(100);
    assertThat(result.allowed()).isFalse();
  }

  @Test
  @DisplayName("When OSRM is too slow the straight-line distance is used without waiting")
  void osrmTimeoutFallsBackToStraightLine() {
    givenAddressFoundAt(42.74, 23.17);
    wireMock.stubFor(
        get(urlMatching("/route/v1/driving/.*"))
            .willReturn(aResponse().withBody("{\"code\":\"Ok\"}").withFixedDelay(3000)));

    Instant start = Instant.now();
    DistanceCheckService.Result result = checkAddress(50, "Божурище");

    assertThat(Duration.between(start, Instant.now())).isLessThan(Duration.ofMillis(2500));
    assertThat(result.allowed()).isTrue();
    assertThat(result.distanceKm()).isLessThan(50);
  }
}
