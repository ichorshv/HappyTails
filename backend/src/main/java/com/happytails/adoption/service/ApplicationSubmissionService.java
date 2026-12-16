package com.happytails.adoption.service;

import com.happytails.adoption.dto.ApplicationAddress;
import com.happytails.adoption.dto.ApplicationCreatedResponse;
import com.happytails.adoption.dto.ApplicationRequest;
import com.happytails.adoption.dto.Coordinates;
import com.happytails.adoption.dto.QuestionnaireAnswers;
import com.happytails.adoption.entity.Application;
import com.happytails.adoption.entity.ApplicationAnswers;
import com.happytails.adoption.enums.AnimalStatus;
import com.happytails.adoption.exception.ApiException;
import com.happytails.adoption.exception.GeocodingUnavailableException;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.ApplicationAnswersRepository;
import com.happytails.adoption.repository.ApplicationRepository;
import com.happytails.adoption.validation.ValidationResult;
import com.happytails.adoption.validation.ValidationRule;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApplicationSubmissionService {

  private static final Logger log = LoggerFactory.getLogger(ApplicationSubmissionService.class);

  private static final Map<String, HttpStatus> RULE_ERROR_STATUS =
      Map.of(
          "APPLICATION_DUPLICATE", HttpStatus.CONFLICT,
          "APPLICATION_LIMIT_REACHED", HttpStatus.UNPROCESSABLE_ENTITY);

  private final List<ValidationRule> rules;
  private final AnimalRepository animalRepository;
  private final ApplicationRepository applicationRepository;
  private final ApplicationAnswersRepository answersRepository;
  private final ApplicationQueueEntryService queueEntryService;
  private final CurrentUserService currentUserService;
  private final GeocodingService geocodingService;
  private final DistanceCheckService distanceCheckService;
  private final ApplicationRefusalNotifier refusalNotifier;

  public ApplicationSubmissionService(
      List<ValidationRule> rules,
      AnimalRepository animalRepository,
      ApplicationRepository applicationRepository,
      ApplicationAnswersRepository answersRepository,
      ApplicationQueueEntryService queueEntryService,
      CurrentUserService currentUserService,
      GeocodingService geocodingService,
      DistanceCheckService distanceCheckService,
      ApplicationRefusalNotifier refusalNotifier) {
    this.rules = rules;
    this.animalRepository = animalRepository;
    this.applicationRepository = applicationRepository;
    this.answersRepository = answersRepository;
    this.queueEntryService = queueEntryService;
    this.currentUserService = currentUserService;
    this.geocodingService = geocodingService;
    this.distanceCheckService = distanceCheckService;
    this.refusalNotifier = refusalNotifier;
  }

  /**
   * Checks and saves a new application. When the application is refused (a rule fails, the address
   * is not found or it is too far), nothing is saved and the applicant also gets an email with the
   * reason.
   *
   * @param request the application with questionnaire answers and address
   * @return the new application: YOUR_TURN or WAITING when it entered the queue, or SUBMITTED when
   *     the address could not be checked yet because the geocoding service is unavailable
   * @throws ApiException when the animal is not available, a rule fails, the address is not found
   *     or the address is too far from the shelter (TOO_FAR)
   */
  @Transactional
  public ApplicationCreatedResponse submit(ApplicationRequest request) {
    Long applicantId = currentUserService.getCurrentUserId();

    requireAvailableAnimal(request.animalId());

    try {
      return createApplication(applicantId, request);
    } catch (ApiException e) {
      // The application is refused and nothing is saved, so the applicant is told why by email.
      // The notifier never throws, so the refusal below is always returned.
      refusalNotifier.notifyRefused(applicantId, request.animalId(), e.getMessage());
      throw e;
    }
  }

  private ApplicationCreatedResponse createApplication(
      Long applicantId, ApplicationRequest request) {
    // Rules run in order; the first failed rule stops the submission.
    for (ValidationRule rule : rules) {
      ValidationResult result = rule.validate(applicantId, request);
      if (!result.passed()) {
        HttpStatus status =
            RULE_ERROR_STATUS.getOrDefault(result.code(), HttpStatus.UNPROCESSABLE_ENTITY);
        throw new ApiException(status, result.code(), result.message());
      }
    }

    ApplicationAddress address = request.address();
    Optional<Coordinates> coordinates = locate(address);

    // The distance rule needs the coordinates, so it runs after the address is found. If the
    // address could not be checked now, the rule is applied later by the scheduled job.
    Optional<DistanceCheckService.Result> distance =
        coordinates.map(point -> requireCloseEnough(point, address.municipality()));

    // The coordinates and the distance are set before the first save, so they are part of the
    // INSERT.
    Application newApplication =
        new Application(
            applicantId,
            request.animalId(),
            address.street(),
            address.city(),
            address.municipality(),
            Instant.now());
    coordinates.ifPresent(
        point ->
            newApplication.setLocation(
                point.latitude(), point.longitude(), distance.orElseThrow().distanceKm()));
    Application application = saveNew(newApplication);

    QuestionnaireAnswers answers = request.answers();
    answersRepository.save(
        new ApplicationAnswers(
            application,
            answers.housingType(),
            answers.hasYard(),
            answers.hasChildrenUnder6(),
            answers.hasCats(),
            answers.hasDogs(),
            answers.hasExperience(),
            answers.hoursAlonePerDay(),
            answers.motivation()));

    if (coordinates.isEmpty()) {
      // The address could not be checked now. The application stays SUBMITTED, outside the queue,
      // and the address is checked again later by a scheduled job.
      return new ApplicationCreatedResponse(application.getId(), application.getStatus());
    }

    // The queue puts the application in line: YOUR_TURN (with a 48-hour deadline) for the first
    // applicant of the animal, WAITING for everyone else.
    Application queued = queueEntryService.onApplicationValidated(application.getId());

    return new ApplicationCreatedResponse(queued.getId(), queued.getStatus());
  }

  /**
   * Finds the coordinates of the address.
   *
   * @return the coordinates, or empty when the geocoding service is unavailable
   * @throws ApiException ADDRESS_NOT_FOUND when the service works but does not know the address
   */
  private Optional<Coordinates> locate(ApplicationAddress address) {
    String searchText = AddressText.of(address.street(), address.city());
    try {
      Coordinates found =
          geocodingService
              .geocode(searchText)
              .orElseThrow(
                  () ->
                      new ApiException(
                          HttpStatus.UNPROCESSABLE_ENTITY,
                          "ADDRESS_NOT_FOUND",
                          "Адресът не беше намерен на картата."));
      return Optional.of(found);
    } catch (GeocodingUnavailableException e) {
      log.warn("Geocoding is unavailable, the application will be checked later", e);
      return Optional.empty();
    }
  }

  /**
   * Applies the distance rule to an address that was found.
   *
   * @return the distance check, to save the distance with the application
   * @throws ApiException TOO_FAR when the address is too far and its municipality is not allowed
   */
  private DistanceCheckService.Result requireCloseEnough(
      Coordinates coordinates, String municipality) {
    DistanceCheckService.Result result = distanceCheckService.check(coordinates, municipality);
    if (!result.allowed()) {
      throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "TOO_FAR", result.tooFarMessage());
    }
    return result;
  }

  /**
   * Saves the new application. The unique index on the active applications of one applicant for one
   * animal is the last guard: when two submissions arrive at the same time, the duplicate rule
   * passes for both and the database lets only one of them through.
   */
  private Application saveNew(Application newApplication) {
    try {
      return applicationRepository.save(newApplication);
    } catch (DataIntegrityViolationException e) {
      if (isActiveApplicationDuplicate(e)) {
        throw new ApiException(
            HttpStatus.CONFLICT,
            "APPLICATION_DUPLICATE",
            "Вече имате активно заявление за това животно.");
      }
      throw e;
    }
  }

  private static boolean isActiveApplicationDuplicate(DataIntegrityViolationException e) {
    String message = e.getMostSpecificCause().getMessage();
    return message != null && message.contains("uq_applications_active_per_animal");
  }

  private void requireAvailableAnimal(Long animalId) {
    boolean available =
        animalRepository
            .findById(animalId)
            .filter(animal -> animal.getStatus() == AnimalStatus.AVAILABLE)
            .isPresent();

    if (!available) {
      throw new ApiException(
          HttpStatus.NOT_FOUND, "ANIMAL_NOT_AVAILABLE", "Животното не е налично за осиновяване.");
    }
  }
}
