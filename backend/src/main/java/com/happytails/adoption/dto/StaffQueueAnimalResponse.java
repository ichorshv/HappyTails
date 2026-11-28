package com.happytails.adoption.dto;

import com.happytails.adoption.enums.AnimalStatus;
import com.happytails.adoption.enums.Species;

/** An animal that has applications in progress, with how many, for the staff queue screen. */
public record StaffQueueAnimalResponse(
    Long animalId, String name, Species species, AnimalStatus status, int activeApplications) {}
