package com.happytails.adoption.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.Application;
import com.happytails.adoption.entity.User;
import com.happytails.adoption.enums.AnimalSize;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.enums.Role;
import com.happytails.adoption.enums.Species;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.ApplicationRepository;
import com.happytails.adoption.repository.UserRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
class QueueEmailIntegrationTest {

  @Autowired private AnimalRepository animalRepository;
  @Autowired private ApplicationRepository applicationRepository;
  @Autowired private UserRepository userRepository;
  @Autowired private StatusTransitionService statusTransitionService;

  // Prevent real emails from being sent during the test.
  @MockitoBean private NotificationService notificationService;

  @Test
  void withdrawingFirstCandidateSendsCorrectQueueEmails() {

    Long animalId = null;
    Long firstId = null;
    Long secondId = null;
    Long thirdId = null;

    Long firstUserId = null;
    Long secondUserId = null;
    Long thirdUserId = null;

    try {
      String suffix = UUID.randomUUID().toString();

      User firstUser = createUser("first-" + suffix + "@example.com");
      User secondUser = createUser("second-" + suffix + "@example.com");
      User thirdUser = createUser("third-" + suffix + "@example.com");

      firstUserId = firstUser.getId();
      secondUserId = secondUser.getId();
      thirdUserId = thirdUser.getId();

      Animal animal =
          new Animal(
              "Queue Email Test Dog",
              Species.DOG,
              24,
              AnimalSize.MEDIUM,
              "Animal for queue email integration testing",
              true,
              true,
              null,
              Set.of(),
              Instant.now());

      animalId = animalRepository.saveAndFlush(animal).getId();

      Instant submittedAt = Instant.parse("2026-11-01T10:00:00Z");

      Application first =
          createApplication(firstUserId, animalId, ApplicationStatus.YOUR_TURN, submittedAt);

      first.setTurnDeadline(Instant.now().plusSeconds(3600));
      firstId = applicationRepository.saveAndFlush(first).getId();

      Application second =
          createApplication(
              secondUserId, animalId, ApplicationStatus.WAITING, submittedAt.plusSeconds(60));

      secondId = applicationRepository.saveAndFlush(second).getId();

      Application third =
          createApplication(
              thirdUserId, animalId, ApplicationStatus.WAITING, submittedAt.plusSeconds(120));

      thirdId = applicationRepository.saveAndFlush(third).getId();

      // This operation commits and triggers AFTER_COMMIT listeners.
      statusTransitionService.changeStatus(firstId, ApplicationStatus.WITHDRAWN);

      Application updatedSecond = applicationRepository.findById(secondId).orElseThrow();

      Application updatedThird = applicationRepository.findById(thirdId).orElseThrow();

      assertEquals(ApplicationStatus.YOUR_TURN, updatedSecond.getStatus());

      assertNotNull(updatedSecond.getTurnDeadline());

      Instant deadline = updatedSecond.getTurnDeadline();

      assertTrue(deadline.isAfter(Instant.now().plus(47, ChronoUnit.HOURS)));
      assertTrue(deadline.isBefore(Instant.now().plus(49, ChronoUnit.HOURS)));

      assertEquals(ApplicationStatus.WAITING, updatedThird.getStatus());

      final Long expectedApplicationId = secondId;

      verify(notificationService)
          .send(
              eq("QUEUE_YOUR_TURN"),
              eq(secondUser.getEmail()),
              argThat(
                  parameters -> {
                    if (!expectedApplicationId.equals(parameters.get("applicationId"))
                        || !"Queue Email Test Dog".equals(parameters.get("animalName"))
                        || !(parameters.get("deadline") instanceof Instant sentDeadline)) {
                      return false;
                    }

                    return Duration.between(deadline, sentDeadline)
                            .abs()
                            .compareTo(Duration.ofMillis(1))
                        < 0;
                  }));

      verify(notificationService)
          .send(
              eq("QUEUE_POSITION_UPDATED"),
              eq(thirdUser.getEmail()),
              eq(
                  Map.of(
                      "applicationId",
                      thirdId,
                      "animalName",
                      "Queue Email Test Dog",
                      "position",
                      2)));

      verify(notificationService, never())
          .send(eq("QUEUE_POSITION_UPDATED"), eq(secondUser.getEmail()), anyMap());

    } finally {
      if (thirdId != null) {
        applicationRepository.deleteById(thirdId);
      }
      if (secondId != null) {
        applicationRepository.deleteById(secondId);
      }
      if (firstId != null) {
        applicationRepository.deleteById(firstId);
      }
      if (animalId != null) {
        animalRepository.deleteById(animalId);
      }
      if (thirdUserId != null) {
        userRepository.deleteById(thirdUserId);
      }
      if (secondUserId != null) {
        userRepository.deleteById(secondUserId);
      }
      if (firstUserId != null) {
        userRepository.deleteById(firstUserId);
      }
    }
  }

  @Test
  @Transactional
  void rollbackDoesNotSendQueueEmails() {
    Animal animal =
        new Animal(
            "Rollback Test Dog",
            Species.DOG,
            24,
            AnimalSize.MEDIUM,
            "Animal for rollback testing",
            true,
            true,
            null,
            Set.of(),
            Instant.now());

    Long animalId = animalRepository.saveAndFlush(animal).getId();

    Application application =
        new Application(999L, animalId, "Test Street", "Sofia", "Sofia", Instant.now());

    application.setStatus(ApplicationStatus.WAITING);

    Long applicationId = applicationRepository.saveAndFlush(application).getId();

    statusTransitionService.changeStatus(applicationId, ApplicationStatus.WITHDRAWN);

    // The changes must be rolled back, not committed.
    TestTransaction.flagForRollback();
    TestTransaction.end();

    verifyNoInteractions(notificationService);

    assertTrue(applicationRepository.findById(applicationId).isEmpty());
  }

  private User createUser(String email) {
    return userRepository.saveAndFlush(
        new User(email, "test-password-hash", "Queue Test User", Role.APPLICANT, Instant.now()));
  }

  private Application createApplication(
      Long applicantId, Long animalId, ApplicationStatus status, Instant submittedAt) {

    Application application =
        new Application(applicantId, animalId, "Test Street", "Sofia", "Sofia", submittedAt);

    application.setStatus(status);
    return application;
  }
}
