package com.happytails.adoption.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.happytails.adoption.config.RoutingProperties;
import com.happytails.adoption.dto.Coordinates;
import com.happytails.adoption.exception.RoutingUnavailableException;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Finds the distance by road with the public OSRM (OpenStreetMap routing) service. */
public class OsrmRoutingService implements RoutingService {

    private final RestClient restClient;

    public OsrmRoutingService(RestClient restClient) {
        this.restClient = restClient;
    }

    /**
     * Prepares the HTTP client: base address of the server and the User-Agent header.
     *
     * @param properties routing settings
     * @param builder client builder (the caller may already have set timeouts on it)
     * @return the client used for all requests to OSRM
     */
    public static RestClient createClient(RoutingProperties properties, RestClient.Builder builder) {
        return builder
                .baseUrl(properties.baseUrl())
                .defaultHeader(HttpHeaders.USER_AGENT, properties.userAgent())
                .build();
    }

    /**
     * Asks OSRM for the route by road.
     *
     * @return the distance in km, or empty when OSRM answers but knows no route
     * @throws RoutingUnavailableException when OSRM cannot be reached or answers with an error
     */
    @Override
    public Optional<Double> drivingDistanceKm(Coordinates from, Coordinates to) {
        RouteResponse response;
        try {
            // OSRM wants the longitude first, then the latitude.
            response =
                    restClient
                            .get()
                            .uri(
                                    "/route/v1/driving/{fromLon},{fromLat};{toLon},{toLat}?overview=false",
                                    from.longitude(),
                                    from.latitude(),
                                    to.longitude(),
                                    to.latitude())
                            .retrieve()
                            .body(RouteResponse.class);
        } catch (RestClientException e) {
            throw new RoutingUnavailableException("OSRM request failed", e);
        }

        if (response == null
                || !"Ok".equals(response.code())
                || response.routes() == null
                || response.routes().isEmpty()) {
            return Optional.empty();
        }
        // OSRM sends the distance in metres.
        return Optional.of(response.routes().get(0).distance() / 1000.0);
    }

    /** The part of the OSRM answer that we use. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record RouteResponse(String code, List<Route> routes) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Route(double distance) {}
}