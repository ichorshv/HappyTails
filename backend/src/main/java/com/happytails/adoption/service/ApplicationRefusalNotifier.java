package com.happytails.adoption.service;

import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.User;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.UserRepository;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Sends the refusal email for an application that was refused while it was being submitted. Such an
 * application is never saved, so no status change happens and the listener cannot send it.
 */
@Component
public class ApplicationRefusalNotifier {

  private static final Logger log = LoggerFactory.getLogger(ApplicationRefusalNotifier.class);

  private final UserRepository userRepository;
  private final AnimalRepository animalRepository;
  private final NotificationService notificationService;

  public ApplicationRefusalNotifier(
      UserRepository userRepository,
      AnimalRepository animalRepository,
      NotificationService notificationService) {
    this.userRepository = userRepository;
    this.animalRepository = animalRepository;
    this.notificationService = notificationService;
  }

  /**
   * Tells the applicant why the application was refused. A problem with the email never hides the
   * refusal itself: it is only logged.
   *
   * @param applicantId the user who submitted the application
   * @param animalId the animal the application was for
   * @param reason the explanation shown to the applicant (the message of the refusal)
   */
  public void notifyRefused(Long applicantId, Long animalId, String reason) {
    try {
      String email = userRepository.findById(applicantId).map(User::getEmail).orElse(null);
      String animalName = animalRepository.findById(animalId).map(Animal::getName).orElse(null);
      if (email == null || animalName == null) {
        log.warn(
            "The refusal email was not sent: no recipient or animal ({}, {})",
            applicantId,
            animalId);
        return;
      }
      notificationService.send(
          "APPLICATION_REJECTED", email, Map.of("animalName", animalName, "reason", reason));
    } catch (RuntimeException e) {
      log.error("The refusal email for user {} could not be sent", applicantId, e);
    }
  }
}
