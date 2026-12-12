package com.happytails.adoption.service;

import com.happytails.adoption.entity.Application;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.repository.ApplicationRepository;
import java.util.EnumSet;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StaffApplicationDecisionService {

  static final String ANIMAL_ADOPTED_REASON = "Животното беше осиновено от друг кандидат.";

  private static final EnumSet<ApplicationStatus> PENDING_STATUSES =
      EnumSet.of(ApplicationStatus.SUBMITTED, ApplicationStatus.WAITING);

  private final ApplicationRepository applicationRepository;
  private final StatusTransitionService statusTransitionService;
  private final AnimalStatusService animalStatusService;

  public StaffApplicationDecisionService(
      ApplicationRepository applicationRepository,
      StatusTransitionService statusTransitionService,
      AnimalStatusService animalStatusService) {
    this.applicationRepository = applicationRepository;
    this.statusTransitionService = statusTransitionService;
    this.animalStatusService = animalStatusService;
  }

  @Transactional
  public Application approve(Long applicationId) {
    Application application =
        statusTransitionService.changeStatus(applicationId, ApplicationStatus.APPROVED);

    animalStatusService.markReserved(application.getAnimalId());

    return application;
  }

  @Transactional
  public Application reject(Long applicationId, String reason) {
    Application application =
        statusTransitionService.changeStatus(applicationId, ApplicationStatus.REJECTED);

    application.setRejectionReason(reason);

    return applicationRepository.save(application);
  }

  @Transactional
  public Application complete(Long applicationId) {
    Application application =
        statusTransitionService.changeStatus(applicationId, ApplicationStatus.COMPLETED);

    animalStatusService.markAdopted(application.getAnimalId());

    applicationRepository
        .findByAnimalIdAndStatusInOrderBySubmittedAtAscIdAsc(
            application.getAnimalId(), PENDING_STATUSES)
        .forEach(other -> reject(other.getId(), ANIMAL_ADOPTED_REASON));

    return application;
  }
}
