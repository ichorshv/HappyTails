package com.happytails.adoption.service;

import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.Application;
import com.happytails.adoption.entity.User;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.ApplicationRepository;
import com.happytails.adoption.repository.UserRepository;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class QueueEmailNotificationListener {

  private static final Logger log = LoggerFactory.getLogger(QueueEmailNotificationListener.class);

  private final ApplicationRepository applicationRepository;
  private final UserRepository userRepository;
  private final AnimalRepository animalRepository;
  private final NotificationService notificationService;

  public QueueEmailNotificationListener(
      ApplicationRepository applicationRepository,
      UserRepository userRepository,
      AnimalRepository animalRepository,
      NotificationService notificationService) {
    this.applicationRepository = applicationRepository;
    this.userRepository = userRepository;
    this.animalRepository = animalRepository;
    this.notificationService = notificationService;
  }

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void onApplicationStatusChanged(ApplicationStatusChanged event) {

    // Initial submission emails are handled by Issue #51.
    if (event.oldStatus() == ApplicationStatus.SUBMITTED) {
      return;
    }

    // Walk cancellation returns the application to YOUR_TURN. The applicant already
    // gets a WALK_CANCELLED email, so skip QUEUE_YOUR_TURN to avoid a duplicate.
    if (event.oldStatus() == ApplicationStatus.WALK_SCHEDULED
        && event.newStatus() == ApplicationStatus.YOUR_TURN) {
      return;
    }

    String template =
        switch (event.newStatus()) {
          case YOUR_TURN -> "QUEUE_YOUR_TURN";
          case APPROVED -> "APPLICATION_APPROVED";
          case REJECTED -> "APPLICATION_REJECTED";
          case EXPIRED -> "APPLICATION_EXPIRED";
          default -> null;
        };

    if (template == null) {
      return;
    }

    try {
      sendNotification(event.applicationId(), template);
    } catch (RuntimeException e) {
      log.error("Failed to send queue notification for application {}", event.applicationId(), e);
    }

    if (event.newStatus() == ApplicationStatus.APPROVED) {
      notifyWaitingApplicants(event.animalId());
    }
  }

  private void notifyWaitingApplicants(Long animalId) {
    for (Application waiting :
        applicationRepository.findByAnimalIdAndStatusInOrderBySubmittedAtAscIdAsc(
            animalId, EnumSet.of(ApplicationStatus.WAITING))) {
      try {
        sendNotification(waiting.getId(), "ANIMAL_RESERVED");
      } catch (RuntimeException e) {
        log.error("Failed to send reserved notification for application {}", waiting.getId(), e);
      }
    }
  }

  private void sendNotification(Long applicationId, String template) {

    Application application = applicationRepository.findById(applicationId).orElse(null);

    if (application == null) {
      return;
    }

    String email =
        userRepository.findById(application.getApplicantId()).map(User::getEmail).orElse(null);

    String animalName =
        animalRepository.findById(application.getAnimalId()).map(Animal::getName).orElse(null);

    if (email == null || animalName == null) {
      log.warn(
          "Queue notification skipped for application {}: missing recipient or animal",
          applicationId);
      return;
    }

    Map<String, Object> parameters = new HashMap<>();
    parameters.put("applicationId", applicationId);
    parameters.put("animalName", animalName);

    if ("QUEUE_YOUR_TURN".equals(template)) {
      if (application.getTurnDeadline() == null) {
        log.warn("Missing turn deadline for application {}", applicationId);
        return;
      }

      parameters.put("deadline", application.getTurnDeadline());
    }

    if ("APPLICATION_REJECTED".equals(template)) {
      String reason = application.getRejectionReason();

      if (reason == null || reason.isBlank()) {
        reason = "Заявлението не отговаря на изискванията.";
      }

      parameters.put("reason", reason);
    }

    notificationService.send(template, email, parameters);
  }
}
