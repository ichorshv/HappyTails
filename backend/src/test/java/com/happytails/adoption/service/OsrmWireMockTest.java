package com.happytails.adoption.service;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlMatching;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.github.tomakehurst.wiremock.http.Fault;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.happytails.adoption.config.RoutingConfig;
import com.happytails.adoption.config.RoutingProperties;
import com.happytails.adoption.dto.Coordinates;
import com.happytails.adoption.exception.RoutingUnavailableException;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/**
 * Tests the real HTTP path to OSRM against a WireMock server. The service is created by {@link
 * RoutingConfig}, so the timeouts that production uses are really tested too.
 */
class OsrmWireMockTest {

  private static final String USER_AGENT = "HappyTails/1.0 (test)";
  private static final Coordinates SOFIA = new Coordinates(42.6977, 23.3219);
  private static final Coordinates PLOVDIV = new Coordinates(42.1354, 24.7453);
  private static final Duration TIMEOUT = Duration.ofMillis(300);

  // OSRM wants the longitude first; the two points are separated by a semicolon.
  private static final String ROUTE_URL =
      "/route/v1/driving/23\\.3219,42\\.6977(;|%3B)24\\.7453,42\\.1354\\?overview=false";

  @RegisterExtension
  static WireMockExtension wireMock =
      WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

  private RoutingService router() {
    RoutingProperties properties =
        new RoutingProperties("osrm", wireMock.baseUrl(), USER_AGENT, TIMEOUT);
    return new RoutingConfig().osrmRoutingService(properties);
  }

  @Test
  @DisplayName("Asks with longitude first and converts metres to kilometres")
  void distanceInKilometres() {
    wireMock.stubFor(
        get(urlMatching(ROUTE_URL))
            .willReturn(
                aResponse()
                    .withHeader("Content-Type", "application/json")
                    .withBody(
                        "{\"code\":\"Ok\",\"routes\":[{\"distance\":145200.5,\"duration\":6000}]}")));

    assertThat(router().drivingDistanceKm(SOFIA, PLOVDIV))
        .hasValueSatisfying(km -> assertThat(km).isCloseTo(145.2, within(0.01)));
    wireMock.verify(
        getRequestedFor(urlMatching(ROUTE_URL)).withHeader("User-Agent", equalTo(USER_AGENT)));
  }

  @Test
  @DisplayName("No route in the answer gives an empty result")
  void noRoute() {
    wireMock.stubFor(
        get(urlMatching(ROUTE_URL))
            .willReturn(
                aResponse()
                    .withHeader("Content-Type", "application/json")
                    .withBody("{\"code\":\"NoRoute\",\"routes\":[]}")));

    assertThat(router().drivingDistanceKm(SOFIA, PLOVDIV)).isEmpty();
  }

  @Test
  @DisplayName("HTTP 500 is reported as RoutingUnavailableException")
  void serverError() {
    wireMock.stubFor(get(urlMatching(ROUTE_URL)).willReturn(aResponse().withStatus(500)));

    assertThatThrownBy(() -> router().drivingDistanceKm(SOFIA, PLOVDIV))
        .isInstanceOf(RoutingUnavailableException.class);
  }

  @Test
  @DisplayName("A too slow answer ends with RoutingUnavailableException after the timeout")
  void timeout() {
    wireMock.stubFor(
        get(urlMatching(ROUTE_URL))
            .willReturn(
                aResponse()
                    .withBody("{\"code\":\"Ok\",\"routes\":[{\"distance\":1000}]}")
                    .withFixedDelay(2000)));
    RoutingService router = router();

    Instant start = Instant.now();
    assertThatThrownBy(() -> router.drivingDistanceKm(SOFIA, PLOVDIV))
        .isInstanceOf(RoutingUnavailableException.class);

    assertThat(Duration.between(start, Instant.now())).isLessThan(Duration.ofMillis(1500));
  }

  @Test
  @DisplayName("A connection that is cut is reported as RoutingUnavailableException")
  void connectionReset() {
    wireMock.stubFor(
        get(urlMatching(ROUTE_URL))
            .willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)));

    assertThatThrownBy(() -> router().drivingDistanceKm(SOFIA, PLOVDIV))
        .isInstanceOf(RoutingUnavailableException.class);
  }
}
