package com.happytails.adoption.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings of the routing service. The values and their defaults are in application.properties.
 * The provider is "fake" by default, so tests and local runs never call the internet; set
 * ROUTING_PROVIDER=osrm to use the real service.
 *
 * @param provider "fake" or "osrm"
 * @param baseUrl address of the OSRM server
 * @param userAgent identifies our application
 * @param timeout how long to wait for an answer before giving up
 */
@ConfigurationProperties(prefix = "routing")
public record RoutingProperties(
        String provider, String baseUrl, String userAgent, Duration timeout) {}