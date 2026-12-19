package com.happytails.adoption.dto;

import com.happytails.adoption.enums.AnimalSize;
import com.happytails.adoption.enums.RequirementType;
import com.happytails.adoption.enums.Sex;
import com.happytails.adoption.enums.Species;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;

public record AnimalRequest(
    @NotBlank @Size(max = 100) String name,
    @NotNull Species species,
    Sex sex,
    @NotNull @Min(0) Integer ageMonths,
    @NotNull AnimalSize size,
    @NotBlank String description,
    @NotNull Boolean vaccinated,
    @NotNull Boolean neutered,
    @Size(max = 1000) String medicalNotes,
    Set<@NotNull RequirementType> requirements) {}
