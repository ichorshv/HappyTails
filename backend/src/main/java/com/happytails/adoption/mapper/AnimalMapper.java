package com.happytails.adoption.mapper;

import com.happytails.adoption.dto.AnimalDetailsResponse;
import com.happytails.adoption.dto.AnimalSummaryResponse;
import com.happytails.adoption.entity.Animal;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class AnimalMapper {

  public AnimalSummaryResponse toSummary(Animal animal, String photoUrl) {
    return new AnimalSummaryResponse(
        animal.getId(),
        animal.getName(),
        animal.getSpecies(),
        animal.getAgeMonths(),
        animal.getSize(),
        animal.isVaccinated(),
        animal.isNeutered(),
        photoUrl);
  }

  public AnimalDetailsResponse toDetails(Animal animal, List<String> photos) {
    return new AnimalDetailsResponse(
        animal.getId(),
        animal.getName(),
        animal.getSpecies(),
        animal.getAgeMonths(),
        animal.getSize(),
        animal.getDescription(),
        animal.isVaccinated(),
        animal.isNeutered(),
        animal.getMedicalNotes(),
        animal.getRequirements().stream().sorted().toList(),
        animal.getStatus(),
        photos);
  }

  public AnimalDetailsResponse toDetails(Animal animal) {
    return new AnimalDetailsResponse(
        animal.getId(),
        animal.getName(),
        animal.getSpecies(),
        animal.getAgeMonths(),
        animal.getSize(),
        animal.getDescription(),
        animal.isVaccinated(),
        animal.isNeutered(),
        animal.getMedicalNotes(),
        animal.getRequirements().stream().sorted().toList(),
        animal.getStatus(),
        List.of());
  }
}
