package com.happytails.adoption.service;

import com.happytails.adoption.dto.StaffApplicationResponse;
import com.happytails.adoption.dto.StaffQueueAnimalResponse;
import com.happytails.adoption.dto.UserResponse;
import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.Application;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.exception.ApiException;
import com.happytails.adoption.repository.ApplicationRepository;
import com.happytails.adoption.validation.ApplicationStatusTransitionValidator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What the staff sees on the applications screen: animals with a queue and the queue itself. */
@Service
public class StaffApplicationQueryService {

  private final ApplicationRepository applicationRepository;
  private final AnimalCatalogService animalCatalogService;
  private final UserService userService;
  private final ApplicationStatusTransitionValidator validator =
      new ApplicationStatusTransitionValidator();

  public StaffApplicationQueryService(
      ApplicationRepository applicationRepository,
      AnimalCatalogService animalCatalogService,
      UserService userService) {
    this.applicationRepository = applicationRepository;
    this.animalCatalogService = animalCatalogService;
    this.userService = userService;
  }

  /** Animals with at least one application in progress, sorted by name. */
  @Transactional(readOnly = true)
  public List<StaffQueueAnimalResponse> animalsWithQueue() {
    Map<Long, Long> counts =
        applicationRepository.findByStatusIn(ApplicationStatus.ACTIVE).stream()
            .collect(Collectors.groupingBy(Application::getAnimalId, Collectors.counting()));
    Map<Long, Animal> animals = animalCatalogService.findByIds(counts.keySet());
    return animals.values().stream()
        .map(
            animal ->
                new StaffQueueAnimalResponse(
                    animal.getId(),
                    animal.getName(),
                    animal.getSpecies(),
                    animal.getStatus(),
                    counts.get(animal.getId()).intValue()))
        .sorted(Comparator.comparing(StaffQueueAnimalResponse::name))
        .toList();
  }

  /**
   * All applications for the animal in the order they were submitted: those in progress get their
   * place in the queue, finished ones come along as history.
   */
  @Transactional(readOnly = true)
  public List<StaffApplicationResponse> queue(Long animalId) {
    if (animalCatalogService.findByIds(List.of(animalId)).isEmpty()) {
      throw new ApiException(HttpStatus.NOT_FOUND, "ANIMAL_NOT_FOUND", "Животното не съществува.");
    }
    List<Application> applications =
        applicationRepository.findByAnimalIdOrderBySubmittedAtAscIdAsc(animalId);
    Map<Long, UserResponse> applicants =
        userService.getUsers(applications.stream().map(Application::getApplicantId).toList());

    List<StaffApplicationResponse> result = new ArrayList<>();
    int position = 0;
    for (Application application : applications) {
      boolean active = ApplicationStatus.ACTIVE.contains(application.getStatus());
      UserResponse applicant = applicants.get(application.getApplicantId());
      result.add(
          new StaffApplicationResponse(
              application.getId(),
              active ? ++position : null,
              application.getApplicantId(),
              applicant == null ? null : applicant.fullName(),
              applicant == null ? null : applicant.email(),
              application.getStatus(),
              application.getCity(),
              application.getMunicipality(),
              application.getDistanceKm(),
              application.getSubmittedAt(),
              application.getTurnDeadline(),
              application.getRejectionReason(),
              actions(application.getStatus())));
    }
    return result;
  }

  /** The staff decisions the status allows now; same rules as the decision endpoints. */
  private List<String> actions(ApplicationStatus status) {
    List<String> actions = new ArrayList<>();
    if (validator.isAllowed(status, ApplicationStatus.APPROVED)) {
      actions.add("APPROVE");
    }
    if (validator.isAllowed(status, ApplicationStatus.REJECTED)) {
      actions.add("REJECT");
    }
    if (validator.isAllowed(status, ApplicationStatus.COMPLETED)) {
      actions.add("COMPLETE");
    }
    return actions;
  }
}
