package com.happytails.adoption.service;

import com.happytails.adoption.dto.MyWalkResponse;
import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.Walk;
import com.happytails.adoption.enums.WalkStatus;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.WalkRepository;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads the walks of the logged in applicant. */
@Service
public class WalkQueryService {

  private final WalkRepository walkRepository;
  private final AnimalRepository animalRepository;
  private final CurrentUserService currentUserService;

  public WalkQueryService(
      WalkRepository walkRepository,
      AnimalRepository animalRepository,
      CurrentUserService currentUserService) {
    this.walkRepository = walkRepository;
    this.animalRepository = animalRepository;
    this.currentUserService = currentUserService;
  }

  @Transactional(readOnly = true)
  public List<MyWalkResponse> findMyWalks() {
    Long applicantId = currentUserService.getCurrentUserId();
    List<Walk> walks =
        walkRepository.findByApplicantIdAndStatusOrderByStartsAt(applicantId, WalkStatus.BOOKED);

    Set<Long> animalIds = walks.stream().map(Walk::getAnimalId).collect(Collectors.toSet());
    Map<Long, String> animalNames =
        animalRepository.findAllById(animalIds).stream()
            .collect(Collectors.toMap(Animal::getId, Animal::getName));

    return walks.stream()
        .map(walk -> MyWalkResponse.from(walk, animalNames.get(walk.getAnimalId())))
        .toList();
  }
}
