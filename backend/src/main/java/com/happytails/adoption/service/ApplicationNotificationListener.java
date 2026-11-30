package com.happytails.adoption.service;

import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.Application;
import com.happytails.adoption.entity.User;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.ApplicationRepository;
import com.happytails.adoption.repository.UserRepository;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Sends the emails about a new application after its status change is saved: a confirmation with
 * the number and the queue position when the application enters the queue, and a refusal with the
 * reason when the address check rejects it.
 */
@Component
public class ApplicationNotificationListener {

  private static final Logger log = LoggerFactory.getLogger(ApplicationNotificationListener.class);

  private static final String DEFAULT_REASON = "Заявлението не премина проверката.";

  private final ApplicationRepository applicationRepository;
  private final UserRepository userRepository;
  private final AnimalRepository animalRepository;
  private final QueueService queueService;
  private final NotificationService notificationService;

  public ApplicationNotificationListener(
      ApplicationRepository applicationRepository,
      UserRepository userRepository,
      AnimalRepository animalRepository,
      QueueService queueService,
      NotificationService notificationService) {
    this.applicationRepository = applicationRepository;
    this.userRepository = userRepository;
    this.animalRepository = animalRepository;
    this.queueService = queueService;
    this.notificationService = notificationService;
  }

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void onApplicationStatusChanged(ApplicationStatusChanged event) {
    // Only the first move of a new application is announced here. Later changes (a staff
    // decision, a walk, a withdrawal) have their own emails.
    if (event.oldStatus() != ApplicationStatus.SUBMITTED) {
      return;
    }

    try {
      switch (event.newStatus()) {
        case WAITING, YOUR_TURN -> sendReceived(event.applicationId());
        case REJECTED -> sendRejected(event.applicationId());
        default -> {}
      }
    } catch (RuntimeException e) {
      // A failed email must not break the status change, which is already saved.
      log.error("The email for application {} could not be sent", event.applicationId(), e);
    }
  }

  private void sendReceived(Long applicationId) {
    send(
        "APPLICATION_RECEIVED",
        applicationId,
        application -> {
          Map<String, Object> parameters = new HashMap<>();

          parameters.put("position", queueService.getQueuePosition(applicationId));

          if (application.getStatus() == ApplicationStatus.YOUR_TURN
              && application.getTurnDeadline() != null) {
            parameters.put("deadline", application.getTurnDeadline());
          }

          return parameters;
        });
  }

  private void sendRejected(Long applicationId) {
    send(
        "APPLICATION_REJECTED",
        applicationId,
        application -> Map.of("reason", reasonOf(application)));
  }

  private void send(
      String template,
      Long applicationId,
      Function<Application, Map<String, Object>> templateParameters) {
    Application application = applicationRepository.findById(applicationId).orElse(null);
    if (application == null) {
      return;
    }

    String email =
        userRepository.findById(application.getApplicantId()).map(User::getEmail).orElse(null);
    String animalName =
        animalRepository.findById(application.getAnimalId()).map(Animal::getName).orElse(null);
    if (email == null || animalName == null) {
      log.warn("The email for application {} was not sent: no recipient or animal", applicationId);
      return;
    }

    Map<String, Object> parameters = new HashMap<>(templateParameters.apply(application));
    parameters.put("animalName", animalName);
    parameters.put("applicationId", applicationId);
    notificationService.send(template, email, parameters);
  }

  private static String reasonOf(Application application) {
    String reason = application.getRejectionReason();
    return reason == null || reason.isBlank() ? DEFAULT_REASON : reason;
  }
}
