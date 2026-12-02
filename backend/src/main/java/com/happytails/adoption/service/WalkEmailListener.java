package com.happytails.adoption.service;

import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.User;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.UserRepository;
import java.time.Instant;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Sends the walk emails after the booking or the cancellation is saved. A failed email does not
 * undo the walk: it is already saved when this runs.
 */
@Component
public class WalkEmailListener {

  static final String BOOKED_TEMPLATE = "WALK_BOOKED";
  static final String CANCELLED_TEMPLATE = "WALK_CANCELLED";

  private static final Logger log = LoggerFactory.getLogger(WalkEmailListener.class);

  private final UserRepository userRepository;
  private final AnimalRepository animalRepository;
  private final NotificationService notificationService;

  public WalkEmailListener(
      UserRepository userRepository,
      AnimalRepository animalRepository,
      NotificationService notificationService) {
    this.userRepository = userRepository;
    this.animalRepository = animalRepository;
    this.notificationService = notificationService;
  }

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void onWalkBooked(WalkBooked event) {
    send(BOOKED_TEMPLATE, event.walkId(), event.applicantId(), event.animalId(), event.startsAt());
  }

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void onWalkCancelled(WalkCancelled event) {
    send(
        CANCELLED_TEMPLATE,
        event.walkId(),
        event.applicantId(),
        event.animalId(),
        event.startsAt());
  }

  private void send(
      String template, Long walkId, Long applicantId, Long animalId, Instant startsAt) {
    try {
      String email = userRepository.findById(applicantId).map(User::getEmail).orElse(null);
      String animalName = animalRepository.findById(animalId).map(Animal::getName).orElse(null);
      if (email == null || animalName == null) {
        log.warn("Walk email {} for walk {} skipped: user or animal not found", template, walkId);
        return;
      }
      notificationService.send(
          template, email, Map.of("animalName", animalName, "startsAt", startsAt));
    } catch (RuntimeException ex) {
      log.error("Walk email {} for walk {} was not sent", template, walkId, ex);
    }
  }
}
