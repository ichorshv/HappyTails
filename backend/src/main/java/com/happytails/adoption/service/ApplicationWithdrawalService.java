package com.happytails.adoption.service;

import com.happytails.adoption.entity.Application;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.exception.ApiException;
import com.happytails.adoption.repository.ApplicationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApplicationWithdrawalService {

  private final ApplicationRepository applicationRepository;
  private final CurrentUserService currentUserService;
  private final StatusTransitionService statusTransitionService;
  private final AnimalStatusService animalStatusService;

  public ApplicationWithdrawalService(
      ApplicationRepository applicationRepository,
      CurrentUserService currentUserService,
      StatusTransitionService statusTransitionService,
      AnimalStatusService animalStatusService) {
    this.applicationRepository = applicationRepository;
    this.currentUserService = currentUserService;
    this.statusTransitionService = statusTransitionService;
    this.animalStatusService = animalStatusService;
  }

  @Transactional
  public Application withdraw(Long applicationId) {
    Long currentUserId = currentUserService.getCurrentUserId();

    Application application =
        applicationRepository
            .findById(applicationId)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.NOT_FOUND,
                        "APPLICATION_NOT_FOUND",
                        "Application not found: " + applicationId));

    if (!application.getApplicantId().equals(currentUserId)) {
      throw new ApiException(
          HttpStatus.FORBIDDEN,
          "APPLICATION_ACCESS_DENIED",
          "You are not allowed to withdraw this application.");
    }

    ApplicationStatus previousStatus = application.getStatus();

    Application updated =
        statusTransitionService.changeStatus(applicationId, ApplicationStatus.WITHDRAWN);

    if (previousStatus == ApplicationStatus.APPROVED) {
      animalStatusService.markAvailable(updated.getAnimalId());
    }

    return updated;
  }
}
