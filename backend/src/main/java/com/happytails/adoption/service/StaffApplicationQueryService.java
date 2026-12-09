package com.happytails.adoption.service;

import com.happytails.adoption.dto.ApplicationAddress;
import com.happytails.adoption.dto.QuestionnaireAnswers;
import com.happytails.adoption.dto.StaffApplicationDetailsResponse;
import com.happytails.adoption.dto.StaffApplicationResponse;
import com.happytails.adoption.dto.StaffQueueAnimalResponse;
import com.happytails.adoption.dto.UserResponse;
import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.Application;
import com.happytails.adoption.entity.ApplicationAnswers;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.exception.ApiException;
import com.happytails.adoption.repository.ApplicationAnswersRepository;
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
  private final ApplicationAnswersRepository answersRepository;
  private final AnimalCatalogService animalCatalogService;
  private final UserService userService;
  private final ApplicationStatusTransitionValidator validator =
          new ApplicationStatusTransitionValidator();

  public StaffApplicationQueryService(
          ApplicationRepository applicationRepository,
          ApplicationAnswersRepository answersRepository,
          AnimalCatalogService animalCatalogService,
          UserService userService) {
    this.applicationRepository = applicationRepository;
    this.answersRepository = answersRepository;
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

  /** One application with the questionnaire answers, for the details window of the staff screen. */
  @Transactional(readOnly = true)
  public StaffApplicationDetailsResponse details(Long id) {
    Application application =
            applicationRepository
                    .findById(id)
                    .orElseThrow(
                            () ->
                                    new ApiException(
                                            HttpStatus.NOT_FOUND,
                                            "APPLICATION_NOT_FOUND",
                                            "Заявлението не съществува."));

    Long applicantId = application.getApplicantId();
    UserResponse applicant = userService.getUsers(List.of(applicantId)).get(applicantId);
    Long animalId = application.getAnimalId();
    Animal animal = animalCatalogService.findByIds(List.of(animalId)).get(animalId);
    QuestionnaireAnswers answers =
            answersRepository.findByApplicationId(id).map(this::toAnswers).orElse(null);

    return new StaffApplicationDetailsResponse(
            application.getId(),
            new StaffApplicationDetailsResponse.Applicant(
                    applicantId,
                    applicant == null ? null : applicant.fullName(),
                    applicant == null ? null : applicant.email()),
            new StaffApplicationDetailsResponse.AnimalRef(
                    animalId, animal == null ? null : animal.getName()),
            application.getStatus(),
            application.getSubmittedAt(),
            answers,
            new ApplicationAddress(
                    application.getStreet(), application.getCity(), application.getMunicipality()),
            application.getDistanceKm(),
            application.getRejectionReason());
  }

  private QuestionnaireAnswers toAnswers(ApplicationAnswers answers) {
    return new QuestionnaireAnswers(
            answers.getHousingType(),
            answers.isHasYard(),
            answers.isHasChildrenUnder6(),
            answers.isHasCats(),
            answers.isHasDogs(),
            answers.isHasExperience(),
            answers.getHoursAlonePerDay(),
            answers.getMotivation());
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