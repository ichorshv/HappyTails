package com.happytails.adoption.service;

import com.happytails.adoption.dto.Coordinates;
import com.happytails.adoption.exception.RoutingUnavailableException;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Distance between two points: by road with OSRM, or in a straight line when OSRM is unavailable
 * or knows no route, so a routing problem never blocks an application.
 */
@Service
public class DistanceService {

    private static final Logger log = LoggerFactory.getLogger(DistanceService.class);

    private final RoutingService routingService;

    public DistanceService(RoutingService routingService) {
        this.routingService = routingService;
    }

    /**
     * @param from start point
     * @param to end point
     * @return the distance in km
     */
    public double distanceKm(Coordinates from, Coordinates to) {
        try {
            Optional<Double> byRoad = routingService.drivingDistanceKm(from, to);
            if (byRoad.isPresent()) {
                return byRoad.get();
            }
            log.info("No route found, using the straight-line distance");
        } catch (RoutingUnavailableException e) {
            log.warn("Routing is unavailable, using the straight-line distance", e);
        }
        return Haversine.distanceKm(from, to);
    }
}