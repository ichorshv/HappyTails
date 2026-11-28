package com.happytails.adoption.service;

import com.happytails.adoption.dto.Coordinates;

/** Straight-line distance between two points on Earth (the haversine formula). */
final class Haversine {

    private static final double EARTH_RADIUS_KM = 6371.0;

    private Haversine() {}

    static double distanceKm(Coordinates from, Coordinates to) {
        double dLat = Math.toRadians(to.latitude() - from.latitude());
        double dLon = Math.toRadians(to.longitude() - from.longitude());

        double a =
                Math.pow(Math.sin(dLat / 2), 2)
                        + Math.cos(Math.toRadians(from.latitude()))
                        * Math.cos(Math.toRadians(to.latitude()))
                        * Math.pow(Math.sin(dLon / 2), 2);

        return 2 * EARTH_RADIUS_KM * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}