package com.happytails.adoption.service;

import com.happytails.adoption.dto.Coordinates;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * Routing stand-in that never calls the internet. Active when {@code routing.provider} is "fake"
 * (the default). It knows no routes, so {@link DistanceService} uses the straight-line distance.
 */
@Service
@ConditionalOnProperty(name = "routing.provider", havingValue = "fake", matchIfMissing = true)
public class FakeRoutingService implements RoutingService {

    @Override
    public Optional<Double> drivingDistanceKm(Coordinates from, Coordinates to) {
        return Optional.empty();
    }
}