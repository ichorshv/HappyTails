package com.happytails.adoption.service;

import com.happytails.adoption.dto.Coordinates;
import com.happytails.adoption.entity.GeoSettings;
import com.happytails.adoption.repository.GeoSettingsRepository;
import java.util.Set;
import org.springframework.stereotype.Service;

/**
 * Checks whether an applicant lives close enough to the shelter: the shelter visits the home after
 * the adoption. An address is accepted when it is within the maximum distance OR its municipality
 * is in the list of allowed municipalities.
 */
@Service
public class DistanceCheckService {

    private static final long SETTINGS_ID = 1L;

    private final GeoSettingsRepository geoSettingsRepository;
    private final DistanceService distanceService;

    public DistanceCheckService(
            GeoSettingsRepository geoSettingsRepository, DistanceService distanceService) {
        this.geoSettingsRepository = geoSettingsRepository;
        this.distanceService = distanceService;
    }

    /**
     * @param distanceKm distance from the shelter to the applicant
     * @param allowed whether the application may continue
     * @param maxDistanceKm the limit that was used, for the message to the applicant
     */
    public record Result(double distanceKm, boolean allowed, double maxDistanceKm) {

        /** Text for the applicant when the address is too far (the same text is used everywhere). */
        public String tooFarMessage() {
            String limit =
                    maxDistanceKm == Math.rint(maxDistanceKm)
                            ? String.valueOf((long) maxDistanceKm)
                            : String.valueOf(maxDistanceKm);
            return "Адресът ви е твърде далеч от приюта. Приемаме кандидати до "
                    + limit
                    + " km разстояние или от определени общини, защото приютът прави посещение след"
                    + " осиновяването.";
        }
    }

    /**
     * @param applicant coordinates of the applicant's address
     * @param municipality municipality written by the applicant in the form
     * @return the distance and whether the address is accepted
     */
    public Result check(Coordinates applicant, String municipality) {
        GeoSettings settings =
                geoSettingsRepository
                        .findById(SETTINGS_ID)
                        .orElseThrow(() -> new IllegalStateException("Geo settings row is missing"));

        Coordinates shelter = new Coordinates(settings.getShelterLat(), settings.getShelterLon());
        double distanceKm = distanceService.distanceKm(shelter, applicant);

        boolean closeEnough = distanceKm <= settings.getMaxDistanceKm();
        boolean allowed = closeEnough || isAllowed(settings.getAllowedMunicipalities(), municipality);

        return new Result(distanceKm, allowed, settings.getMaxDistanceKm());
    }

    private boolean isAllowed(Set<String> allowedMunicipalities, String municipality) {
        String wanted = municipality.trim();
        return allowedMunicipalities.stream().anyMatch(name -> name.trim().equalsIgnoreCase(wanted));
    }
}