package com.happytails.adoption.dto;

/**
 * One adopted animal on the map of the admin panel. The coordinates are rounded to 2 decimal places
 * (about 1 km), so the exact address of the adopter is not shown.
 */
public record AdoptedMapPoint(Long animalId, String animalName, double lat, double lon) {}
