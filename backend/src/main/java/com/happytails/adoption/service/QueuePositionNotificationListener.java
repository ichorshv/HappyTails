package com.happytails.adoption.service;

import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.Application;
import com.happytails.adoption.entity.User;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.ApplicationRepository;
import com.happytails.adoption.repository.UserRepository;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class QueuePositionNotificationListener {

  private static final Logger log =
      LoggerFactory.getLogger(QueuePositionNotificationListener.class);

  private static final EnumSet<ApplicationStatus> QUEUE_STATUSES =
      EnumSet.of(
          ApplicationStatus.WAITING, ApplicationStatus.YOUR_TURN, ApplicationStatus.WALK_SCHEDULED);

  private final ApplicationRepository applicationRepository;
  private final UserRepository userRepository;
  private final AnimalRepository animalRepository;
  private final NotificationService notificationService;

  public QueuePositionNotificationListener(
      ApplicationRepository applicationRepository,
      UserRepository userRepository,
      AnimalRepository animalRepository,
      NotificationService notificationService) {
    this.applicationRepository = applicationRepository;
    this.userRepository = userRepository;
    this.animalRepository = animalRepository;
    this.notificationService = notificationService;
  }

  @Order(Ordered.LOWEST_PRECEDENCE)
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void onQueuePositionsChanged(QueuePositionsChanged event) {
    try {
      notifyChangedPositions(event);
    } catch (RuntimeException e) {
      log.error(
          "Failed to process queue position notifications for animal {}", event.animalId(), e);
    }
  }

  private void notifyChangedPositions(QueuePositionsChanged event) {

    List<Application> queue =
        applicationRepository.findByAnimalIdAndStatusInOrderBySubmittedAtAscIdAsc(
            event.animalId(), QUEUE_STATUSES);

    String animalName =
        animalRepository.findById(event.animalId()).map(Animal::getName).orElse(null);

    if (animalName == null) {
      log.warn("Queue position notifications skipped: animal {} not found", event.animalId());
      return;
    }

    Map<Long, Integer> previousPositions = event.previousPositions();

    for (int i = 0; i < queue.size(); i++) {
      Application application = queue.get(i);

      // YOUR_TURN has its own email with the deadline.
      if (application.getStatus() != ApplicationStatus.WAITING) {
        continue;
      }

      Integer previousPosition = previousPositions.get(application.getId());
      int currentPosition = i + 1;

      if (previousPosition == null || previousPosition == currentPosition || currentPosition == 1) {
        continue;
      }

      try {
        String email =
            userRepository.findById(application.getApplicantId()).map(User::getEmail).orElse(null);

        if (email == null) {
          continue;
        }

        notificationService.send(
            "QUEUE_POSITION_UPDATED",
            email,
            Map.of(
                "applicationId", application.getId(),
                "animalName", animalName,
                "position", currentPosition));

      } catch (RuntimeException e) {
        log.error("Failed to send position update for application {}", application.getId(), e);
      }
    }
  }
}
