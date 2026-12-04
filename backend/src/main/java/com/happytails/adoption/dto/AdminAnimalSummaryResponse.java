package com.happytails.adoption.dto;

import com.happytails.adoption.enums.AnimalSize;
import com.happytails.adoption.enums.AnimalStatus;
import com.happytails.adoption.enums.Species;

/** One animal in the staff list: the same as in the catalog, plus the status. */
public record AdminAnimalSummaryResponse(
    Long id,
    String name,
    Species species,
    int ageMonths,
    AnimalSize size,
    boolean vaccinated,
    boolean neutered,
    String photoUrl,
    AnimalStatus status) {}
