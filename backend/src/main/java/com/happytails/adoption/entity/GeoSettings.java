package com.happytails.adoption.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.util.HashSet;
import java.util.Set;

/** Settings of the distance rule: where the shelter is and which applicants are close enough. */
@Entity
@Table(name = "geo_settings")
public class GeoSettings {

    @Id private Long id;

    @Column(name = "shelter_lat", nullable = false)
    private double shelterLat;

    @Column(name = "shelter_lon", nullable = false)
    private double shelterLon;

    @Column(name = "max_distance_km", nullable = false)
    private double maxDistanceKm;

    // The list is short, so it is loaded together with the settings.
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "geo_allowed_municipalities",
            joinColumns = @JoinColumn(name = "settings_id"))
    @Column(name = "municipality", nullable = false, length = 100)
    private Set<String> allowedMunicipalities = new HashSet<>();

    protected GeoSettings() {}

    public GeoSettings(
            Long id,
            double shelterLat,
            double shelterLon,
            double maxDistanceKm,
            Set<String> allowedMunicipalities) {
        this.id = id;
        this.shelterLat = shelterLat;
        this.shelterLon = shelterLon;
        this.maxDistanceKm = maxDistanceKm;
        this.allowedMunicipalities.addAll(allowedMunicipalities);
    }

    public Long getId() {
        return id;
    }

    public double getShelterLat() {
        return shelterLat;
    }

    public void setShelterLat(double shelterLat) {
        this.shelterLat = shelterLat;
    }

    public double getShelterLon() {
        return shelterLon;
    }

    public void setShelterLon(double shelterLon) {
        this.shelterLon = shelterLon;
    }

    public double getMaxDistanceKm() {
        return maxDistanceKm;
    }

    public void setMaxDistanceKm(double maxDistanceKm) {
        this.maxDistanceKm = maxDistanceKm;
    }

    public Set<String> getAllowedMunicipalities() {
        return allowedMunicipalities;
    }

    /** Replaces the whole list of allowed municipalities. */
    public void setAllowedMunicipalities(Set<String> municipalities) {
        this.allowedMunicipalities.clear();
        this.allowedMunicipalities.addAll(municipalities);
    }
}