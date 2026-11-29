package com.happytails.adoption.service;

import com.happytails.adoption.dto.Coordinates;
import com.happytails.adoption.entity.Application;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.exception.GeocodingUnavailableException;
import com.happytails.adoption.repository.ApplicationRepository;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Checks the address of an application that was saved as SUBMITTED because the geocoding service
 * was unavailable at the time.
 */
@Service
public class PendingAddressCheckService {

  private static final Logger log = LoggerFactory.getLogger(PendingAddressCheckService.class);

  private final ApplicationRepository applicationRepository;
  private final GeocodingService geocodingService;
  private final ApplicationQueueEntryService queueEntryService;
  private final StatusTransitionService statusTransitionService;
  private final DistanceCheckService distanceCheckService;

  public PendingAddressCheckService(
      ApplicationRepository applicationRepository,
      GeocodingService geocodingService,
      ApplicationQueueEntryService queueEntryService,
      StatusTransitionService statusTransitionService,
      DistanceCheckService distanceCheckService) {
    this.applicationRepository = applicationRepository;
    this.geocodingService = geocodingService;
    this.queueEntryService = queueEntryService;
    this.statusTransitionService = statusTransitionService;
    this.distanceCheckService = distanceCheckService;
  }

  /**
   * Looks up the address of one application. If it is found and close enough to the shelter (or in
   * an allowed municipality), the coordinates and the distance are saved and the application enters
   * the queue. If it is not found, or it is too far, the application is rejected. Applications that
   * are no longer SUBMITTED or already have coordinates are skipped.
   *
   * @param applicationId the application to check
   * @throws GeocodingUnavailableException when the geocoding service is still unavailable; the
   *     application is left unchanged and can be checked again later
   */
  @Transactional
  public void checkAddress(Long applicationId) {
    Application application = applicationRepository.findById(applicationId).orElse(null);
    if (application == null
        || application.getStatus() != ApplicationStatus.SUBMITTED
        || application.getLatitude() != null) {
      return;
    }

    Optional<Coordinates> found =
        geocodingService.geocode(AddressText.of(application.getStreet(), application.getCity()));

    if (found.isEmpty()) {
      log.info("Address of application {} was not found, rejecting it", applicationId);
      reject(application, "Адресът не беше намерен на картата.");
      return;
    }

    Coordinates coordinates = found.get();
    DistanceCheckService.Result distance =
        distanceCheckService.check(coordinates, application.getMunicipality());

    if (!distance.allowed()) {
      log.info("Application {} is too far from the shelter, rejecting it", applicationId);
      reject(application, distance.tooFarMessage());
      return;
    }

    application.setLocation(coordinates.latitude(), coordinates.longitude(), distance.distanceKm());
    // The queue reloads the application from the database, so the coordinates are saved first.
    applicationRepository.saveAndFlush(application);
    queueEntryService.onApplicationValidated(applicationId);
  }

  private void reject(Application application, String reason) {
    // The status change reloads the application from the database, which would drop a reason that
    // is set before it. So the reason is set after the change and saved.
    Application rejected =
        statusTransitionService.changeStatus(application.getId(), ApplicationStatus.REJECTED);
    rejected.setRejectionReason(reason);
    applicationRepository.save(rejected);
  }
}
