package com.happytails.adoption.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.happytails.adoption.dto.Coordinates;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HaversineTest {

    private static final Coordinates SOFIA = new Coordinates(42.6977, 23.3219);
    private static final Coordinates PLOVDIV = new Coordinates(42.1354, 24.7453);

    @Test
    @DisplayName("The distance from a point to itself is 0")
    void samePointIsZero() {
        assertThat(Haversine.distanceKm(SOFIA, SOFIA)).isCloseTo(0.0, within(0.001));
    }

    @Test
    @DisplayName("Sofia to Plovdiv is about 132.5 km in a straight line")
    void sofiaToPlovdiv() {
        assertThat(Haversine.distanceKm(SOFIA, PLOVDIV)).isCloseTo(132.5, within(1.0));
    }

    @Test
    @DisplayName("The distance does not depend on the direction")
    void distanceIsSymmetric() {
        assertThat(Haversine.distanceKm(SOFIA, PLOVDIV))
                .isCloseTo(Haversine.distanceKm(PLOVDIV, SOFIA), within(0.0001));
    }
}