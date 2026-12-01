package com.happytails.adoption.service;

import com.happytails.adoption.entity.Application;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.exception.ApiException;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.ApplicationRepository;
import com.happytails.adoption.validation.ApplicationStatusTransitionValidator;
import jakarta.persistence.EntityManager;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StatusTransitionService {

  private final ApplicationRepository applicationRepository;
  private final ApplicationEventPublisher eventPublisher;
  private final AnimalRepository animalRepository;
  private final EntityManager entityManager;

  private final ApplicationStatusTransitionValidator validator =
      new ApplicationStatusTransitionValidator();

  private static final EnumSet<ApplicationStatus> QUEUE_STATUSES =
      EnumSet.of(
          ApplicationStatus.WAITING, ApplicationStatus.YOUR_TURN, ApplicationStatus.WALK_SCHEDULED);

  public StatusTransitionService(
      ApplicationRepository applicationRepository,
      AnimalRepository animalRepository,
      EntityManager entityManager,
      ApplicationEventPublisher eventPublisher) {

    this.applicationRepository = applicationRepository;
    this.animalRepository = animalRepository;
    this.entityManager = entityManager;
    this.eventPublisher = eventPublisher;
  }

  @Transactional
  public Application changeStatus(Long applicationId, ApplicationStatus newStatus) {

    Application application =
        applicationRepository
            .findById(applicationId)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.NOT_FOUND,
                        "APPLICATION_NOT_FOUND",
                        "Application not found: " + applicationId));

    Long animalId = application.getAnimalId();

    // Lock the animal to serialize status changes for its queue.
    animalRepository
        .findByIdForUpdate(animalId)
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.NOT_FOUND, "ANIMAL_NOT_FOUND", "Animal not found: " + animalId));

    // Reload the current state after acquiring the lock.
    entityManager.refresh(application);

    ApplicationStatus oldStatus = application.getStatus();

    try {
      validator.validate(oldStatus, newStatus);
    } catch (IllegalArgumentException ex) {
      throw new ApiException(
          HttpStatus.CONFLICT, "APPLICATION_INVALID_STATUS_TRANSITION", ex.getMessage());
    }

    boolean leavingQueue =
        QUEUE_STATUSES.contains(oldStatus) && !QUEUE_STATUSES.contains(newStatus);

    Map<Long, Integer> previousPositions =
        leavingQueue ? snapshotQueuePositions(animalId) : Map.of();

    application.setStatus(newStatus);

    Application saved = applicationRepository.save(application);

    eventPublisher.publishEvent(
        new ApplicationStatusChanged(applicationId, animalId, oldStatus, newStatus));

    if (leavingQueue) {
      eventPublisher.publishEvent(new QueuePositionsChanged(animalId, previousPositions));
    }

    return saved;
  }

  private Map<Long, Integer> snapshotQueuePositions(Long animalId) {

    List<Application> queue =
        applicationRepository.findByAnimalIdAndStatusInOrderBySubmittedAtAscIdAsc(
            animalId, QUEUE_STATUSES);

    Map<Long, Integer> positions = new HashMap<>();

    for (int i = 0; i < queue.size(); i++) {
      positions.put(queue.get(i).getId(), i + 1);
    }

    return positions;
  }
}
