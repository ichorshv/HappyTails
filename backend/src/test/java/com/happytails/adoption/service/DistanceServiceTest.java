package com.happytails.adoption.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.happytails.adoption.dto.Coordinates;
import com.happytails.adoption.exception.RoutingUnavailableException;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DistanceServiceTest {

    private static final Coordinates SOFIA = new Coordinates(42.6977, 23.3219);
    private static final Coordinates PLOVDIV = new Coordinates(42.1354, 24.7453);

    private final RoutingService routing = mock(RoutingService.class);
    private final DistanceService service = new DistanceService(routing);

    @Test
    @DisplayName("A route from the routing service is used as it is")
    void usesRouteDistance() {
        when(routing.drivingDistanceKm(SOFIA, PLOVDIV)).thenReturn(Optional.of(145.2));

        assertThat(service.distanceKm(SOFIA, PLOVDIV)).isEqualTo(145.2);
    }

    @Test
    @DisplayName("When no route is found the straight-line distance is used")
    void noRouteFallsBack() {
        when(routing.drivingDistanceKm(SOFIA, PLOVDIV)).thenReturn(Optional.empty());

        assertThat(service.distanceKm(SOFIA, PLOVDIV)).isCloseTo(132.5, within(1.0));
    }

    @Test
    @DisplayName("When the routing service is unavailable the straight-line distance is used")
    void unavailableFallsBack() {
        when(routing.drivingDistanceKm(SOFIA, PLOVDIV))
                .thenThrow(new RoutingUnavailableException("down", new RuntimeException()));

        assertThat(service.distanceKm(SOFIA, PLOVDIV)).isCloseTo(132.5, within(1.0));
    }
}