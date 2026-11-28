package com.happytails.adoption.service;

import com.happytails.adoption.dto.Coordinates;
import java.util.Optional;

public interface RoutingService {

    /**
     * Distance by road between two points.
     *
     * @return the distance in km, or empty when no route is known
     * @throws com.happytails.adoption.exception.RoutingUnavailableException when the routing service
     *     cannot be reached or answers badly
     */
    Optional<Double> drivingDistanceKm(Coordinates from, Coordinates to);
}