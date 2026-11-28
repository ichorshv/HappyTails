package com.happytails.adoption.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.happytails.adoption.dto.Coordinates;
import com.happytails.adoption.exception.RoutingUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class OsrmRoutingServiceTest {

    private static final Coordinates SOFIA = new Coordinates(42.6977, 23.3219);
    private static final Coordinates PLOVDIV = new Coordinates(42.1354, 24.7453);

    private MockRestServiceServer server;
    private OsrmRoutingService service;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://osrm.test");
        server = MockRestServiceServer.bindTo(builder).build();
        service = new OsrmRoutingService(builder.build());
    }

    @Test
    @DisplayName("The distance from OSRM is converted from metres to kilometres")
    void convertsMetresToKilometres() {
        server
                .expect(requestTo(containsString("/route/v1/driving/23.3219,42.6977;24.7453,42.1354")))
                .andRespond(
                        withSuccess(
                                "{\"code\":\"Ok\",\"routes\":[{\"distance\":145200.5,\"duration\":6000}]}",
                                MediaType.APPLICATION_JSON));

        assertThat(service.drivingDistanceKm(SOFIA, PLOVDIV))
                .hasValueSatisfying(km -> assertThat(km).isCloseTo(145.2, within(0.01)));
    }

    @Test
    @DisplayName("No route in the answer gives an empty result")
    void noRouteIsEmpty() {
        server
                .expect(requestTo(containsString("/route/v1/driving/")))
                .andRespond(withSuccess("{\"code\":\"NoRoute\",\"routes\":[]}", MediaType.APPLICATION_JSON));

        assertThat(service.drivingDistanceKm(SOFIA, PLOVDIV)).isEmpty();
    }

    @Test
    @DisplayName("A server error is reported as RoutingUnavailableException")
    void serverErrorIsUnavailable() {
        server.expect(requestTo(containsString("/route/v1/driving/"))).andRespond(withServerError());

        assertThatThrownBy(() -> service.drivingDistanceKm(SOFIA, PLOVDIV))
                .isInstanceOf(RoutingUnavailableException.class);
    }
}