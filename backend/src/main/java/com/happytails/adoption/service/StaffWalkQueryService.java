package com.happytails.adoption.service;

import com.happytails.adoption.dto.StaffWalkResponse;
import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.User;
import com.happytails.adoption.entity.Walk;
import com.happytails.adoption.enums.WalkStatus;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.UserRepository;
import com.happytails.adoption.repository.WalkRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads the booked walks of one day for the staff and admin schedule. */
@Service
public class StaffWalkQueryService {

  /** The shelter works in Bulgarian time, so a "day" starts and ends at Sofia midnight. */
  private static final ZoneId SHELTER_ZONE = ZoneId.of("Europe/Sofia");

  private final WalkRepository walkRepository;
  private final AnimalRepository animalRepository;
  private final UserRepository userRepository;

  public StaffWalkQueryService(
      WalkRepository walkRepository,
      AnimalRepository animalRepository,
      UserRepository userRepository) {
    this.walkRepository = walkRepository;
    this.animalRepository = animalRepository;
    this.userRepository = userRepository;
  }

  @Transactional(readOnly = true)
  public List<StaffWalkResponse> findWalksOn(LocalDate date) {
    Instant from = date.atStartOfDay(SHELTER_ZONE).toInstant();
    Instant to = date.plusDays(1).atStartOfDay(SHELTER_ZONE).toInstant();
    List<Walk> walks =
        walkRepository.findByStatusAndStartsAtGreaterThanEqualAndStartsAtLessThanOrderByStartsAt(
            WalkStatus.BOOKED, from, to);

    Set<Long> animalIds = walks.stream().map(Walk::getAnimalId).collect(Collectors.toSet());
    Set<Long> applicantIds = walks.stream().map(Walk::getApplicantId).collect(Collectors.toSet());

    Map<Long, String> animalNames =
        animalRepository.findAllById(animalIds).stream()
            .collect(Collectors.toMap(Animal::getId, Animal::getName));
    Map<Long, User> applicants =
        userRepository.findAllById(applicantIds).stream()
            .collect(Collectors.toMap(User::getId, user -> user));

    return walks.stream()
        .map(
            walk -> {
              User applicant = applicants.get(walk.getApplicantId());
              return StaffWalkResponse.from(
                  walk,
                  animalNames.get(walk.getAnimalId()),
                  applicant == null ? null : applicant.getFullName());
            })
        .toList();
  }
}
