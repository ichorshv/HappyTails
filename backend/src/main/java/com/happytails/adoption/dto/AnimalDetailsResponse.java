package com.happytails.adoption.dto;

import com.happytails.adoption.enums.AnimalSize;
import com.happytails.adoption.enums.AnimalStatus;
import com.happytails.adoption.enums.RequirementType;
import com.happytails.adoption.enums.Sex;
import com.happytails.adoption.enums.Species;
import java.util.List;

public record AnimalDetailsResponse(
    Long id,
    String name,
    Species species,
    Sex sex,
    int ageMonths,
    AnimalSize size,
    String description,
    boolean vaccinated,
    boolean neutered,
    String medicalNotes,
    List<RequirementType> requirements,
    AnimalStatus status,
    List<String> photos,
    int queueSize) {}
