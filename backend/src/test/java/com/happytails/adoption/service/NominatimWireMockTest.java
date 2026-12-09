package com.happytails.adoption.service;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.tomakehurst.wiremock.http.Fault;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.happytails.adoption.config.GeocodingConfig;
import com.happytails.adoption.config.GeocodingProperties;
import com.happytails.adoption.dto.Coordinates;
import com.happytails.adoption.exception.GeocodingUnavailableException;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/**
 * Tests the real HTTP path to Nominatim against a WireMock server. The service is created by {@link
 * GeocodingConfig}, so the timeouts that production uses are really tested too, which a mocked HTTP
 * client cannot do.
 */
class NominatimWireMockTest {

  private static final String USER_AGENT = "HappyTails/1.0 (test)";
  private static final String ADDRESS = "ул. Христо Ботев 3, Божурище";
  private static final String FOUND = "[{\"lat\":\"42.7\",\"lon\":\"23.2\"}]";
  private static final Duration TIMEOUT = Duration.ofMillis(300);

  @RegisterExtension
  static WireMockExtension wireMock =
      WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

  private GeocodingService geocoder() {
    GeocodingProperties properties =
        new GeocodingProperties(
            "nominatim", wireMock.baseUrl(), USER_AGENT, Duration.ZERO, TIMEOUT);
    return new GeocodingConfig().nominatimGeocodingService(properties);
  }

  @Test
  @DisplayName("Finds the address and sends the query and the User-Agent header")
  void findsAddress() {
    wireMock.stubFor(
        get(urlPathEqualTo("/search"))
            .willReturn(
                aResponse().withHeader("Content-Type", "application/json").withBody(FOUND)));

    Optional<Coordinates> result = geocoder().geocode(ADDRESS);

    assertThat(result).contains(new Coordinates(42.7, 23.2));
    wireMock.verify(
        getRequestedFor(urlPathEqualTo("/search"))
            .withQueryParam("q", equalTo(ADDRESS))
            .withQueryParam("format", equalTo("jsonv2"))
            .withQueryParam("limit", equalTo("1"))
            .withHeader("User-Agent", equalTo(USER_AGENT)));
  }

  @Test
  @DisplayName("An address that Nominatim does not know gives an empty result")
  void unknownAddress() {
    wireMock.stubFor(
        get(urlPathEqualTo("/search"))
            .willReturn(aResponse().withHeader("Content-Type", "application/json").withBody("[]")));

    assertThat(geocoder().geocode(ADDRESS)).isEmpty();
  }

  @Test
  @DisplayName("HTTP 500 is reported as GeocodingUnavailableException")
  void serverError() {
    wireMock.stubFor(get(urlPathEqualTo("/search")).willReturn(aResponse().withStatus(500)));

    assertThatThrownBy(() -> geocoder().geocode(ADDRESS))
        .isInstanceOf(GeocodingUnavailableException.class);
  }

  @Test
  @DisplayName("A too slow answer ends with GeocodingUnavailableException after the timeout")
  void timeout() {
    wireMock.stubFor(
        get(urlPathEqualTo("/search"))
            .willReturn(aResponse().withBody(FOUND).withFixedDelay(2000)));
    GeocodingService geocoder = geocoder();

    Instant start = Instant.now();
    assertThatThrownBy(() -> geocoder.geocode(ADDRESS))
        .isInstanceOf(GeocodingUnavailableException.class);

    assertThat(Duration.between(start, Instant.now())).isLessThan(Duration.ofMillis(1500));
  }

  @Test
  @DisplayName("A connection that is cut is reported as GeocodingUnavailableException")
  void connectionReset() {
    wireMock.stubFor(
        get(urlPathEqualTo("/search"))
            .willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)));

    assertThatThrownBy(() -> geocoder().geocode(ADDRESS))
        .isInstanceOf(GeocodingUnavailableException.class);
  }
}
