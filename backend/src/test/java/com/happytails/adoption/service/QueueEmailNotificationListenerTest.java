package com.happytails.adoption.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.Application;
import com.happytails.adoption.entity.User;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.ApplicationRepository;
import com.happytails.adoption.repository.UserRepository;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class QueueEmailNotificationListenerTest {

  private ApplicationRepository applicationRepository;
  private UserRepository userRepository;
  private AnimalRepository animalRepository;
  private NotificationService notificationService;
  private QueueEmailNotificationListener listener;

  private static final String EMAIL = "candidate@example.com";
  private static final Instant DEADLINE = Instant.parse("2026-12-02T12:00:00Z");

  @BeforeEach
  void setUp() {
    applicationRepository = mock(ApplicationRepository.class);
    userRepository = mock(UserRepository.class);
    animalRepository = mock(AnimalRepository.class);
    notificationService = mock(NotificationService.class);

    listener =
        new QueueEmailNotificationListener(
            applicationRepository, userRepository, animalRepository, notificationService);
  }

  @Test
  void sendsYourTurnEmailWithDeadline() {
    givenApplication(ApplicationStatus.YOUR_TURN, DEADLINE, null);

    listener.onApplicationStatusChanged(
        changed(ApplicationStatus.WAITING, ApplicationStatus.YOUR_TURN));

    verify(notificationService)
        .send(
            "QUEUE_YOUR_TURN",
            EMAIL,
            Map.of("applicationId", 15L, "animalName", "Rex", "deadline", DEADLINE));
  }

  @Test
  void sendsApprovedEmail() {
    givenApplication(ApplicationStatus.APPROVED, null, null);

    listener.onApplicationStatusChanged(
        changed(ApplicationStatus.WALK_SCHEDULED, ApplicationStatus.APPROVED));

    verify(notificationService)
        .send("APPLICATION_APPROVED", EMAIL, Map.of("applicationId", 15L, "animalName", "Rex"));
  }

  @Test
  void approvalTellsWaitingApplicantsThatTheAnimalIsReserved() {
    givenApplication(ApplicationStatus.APPROVED, null, null);
    Application waiting =
        new Application(
            2L, 7L, "Other Street", "Sofia", "Sofia", Instant.parse("2026-11-30T11:00:00Z"));
    waiting.setStatus(ApplicationStatus.WAITING);
    ReflectionTestUtils.setField(waiting, "id", 16L);
    User waitingUser = mock(User.class);
    when(waitingUser.getEmail()).thenReturn("waiting@example.com");
    when(applicationRepository.findById(16L)).thenReturn(Optional.of(waiting));
    when(userRepository.findById(2L)).thenReturn(Optional.of(waitingUser));
    when(applicationRepository.findByAnimalIdAndStatusInOrderBySubmittedAtAscIdAsc(
            7L, EnumSet.of(ApplicationStatus.WAITING)))
        .thenReturn(List.of(waiting));

    listener.onApplicationStatusChanged(
        changed(ApplicationStatus.WALK_SCHEDULED, ApplicationStatus.APPROVED));

    verify(notificationService)
        .send("APPLICATION_APPROVED", EMAIL, Map.of("applicationId", 15L, "animalName", "Rex"));
    verify(notificationService)
        .send(
            "ANIMAL_RESERVED",
            "waiting@example.com",
            Map.of("applicationId", 16L, "animalName", "Rex"));
  }

  @Test
  void sendsStaffRejectionWithReason() {
    givenApplication(ApplicationStatus.REJECTED, null, "Requirements not met");

    listener.onApplicationStatusChanged(
        changed(ApplicationStatus.WALK_SCHEDULED, ApplicationStatus.REJECTED));

    verify(notificationService)
        .send(
            "APPLICATION_REJECTED",
            EMAIL,
            Map.of(
                "applicationId", 15L,
                "animalName", "Rex",
                "reason", "Requirements not met"));
  }

  @Test
  void sendsExpiredEmail() {
    givenApplication(ApplicationStatus.EXPIRED, null, null);

    listener.onApplicationStatusChanged(
        changed(ApplicationStatus.YOUR_TURN, ApplicationStatus.EXPIRED));

    verify(notificationService)
        .send("APPLICATION_EXPIRED", EMAIL, Map.of("applicationId", 15L, "animalName", "Rex"));
  }

  @Test
  void initialSubmissionIsHandledByExistingListener() {
    listener.onApplicationStatusChanged(
        changed(ApplicationStatus.SUBMITTED, ApplicationStatus.YOUR_TURN));

    listener.onApplicationStatusChanged(
        changed(ApplicationStatus.SUBMITTED, ApplicationStatus.REJECTED));

    verifyNoInteractions(
        applicationRepository, userRepository,
        animalRepository, notificationService);
  }

  @Test
  void irrelevantStatusChangesSendNothing() {
    listener.onApplicationStatusChanged(
        changed(ApplicationStatus.YOUR_TURN, ApplicationStatus.WALK_SCHEDULED));

    listener.onApplicationStatusChanged(
        changed(ApplicationStatus.APPROVED, ApplicationStatus.COMPLETED));

    verifyNoInteractions(notificationService, applicationRepository);
  }

  @Test
  void missingDeadlinePreventsYourTurnEmail() {
    givenApplication(ApplicationStatus.YOUR_TURN, null, null);

    listener.onApplicationStatusChanged(
        changed(ApplicationStatus.WAITING, ApplicationStatus.YOUR_TURN));

    verifyNoInteractions(notificationService);
  }

  @Test
  void emailFailureDoesNotBreakStatusChange() {
    givenApplication(ApplicationStatus.APPROVED, null, null);

    doThrow(new RuntimeException("Email provider unavailable"))
        .when(notificationService)
        .send(eq("APPLICATION_APPROVED"), eq(EMAIL), anyMap());

    assertDoesNotThrow(
        () ->
            listener.onApplicationStatusChanged(
                changed(ApplicationStatus.WALK_SCHEDULED, ApplicationStatus.APPROVED)));
  }

  @Test
  void cancelledWalkReturningToYourTurnSendsNoQueueEmail() {
    givenApplication(ApplicationStatus.YOUR_TURN, DEADLINE, null);

    listener.onApplicationStatusChanged(
        changed(ApplicationStatus.WALK_SCHEDULED, ApplicationStatus.YOUR_TURN));

    verifyNoInteractions(notificationService);
  }

  private ApplicationStatusChanged changed(
      ApplicationStatus oldStatus, ApplicationStatus newStatus) {
    return new ApplicationStatusChanged(15L, 7L, oldStatus, newStatus);
  }

  private void givenApplication(ApplicationStatus status, Instant deadline, String reason) {

    Application application =
        new Application(
            1L, 7L, "Test Street", "Sofia", "Sofia", Instant.parse("2026-11-30T10:00:00Z"));

    application.setStatus(status);
    application.setTurnDeadline(deadline);
    application.setRejectionReason(reason);

    User user = mock(User.class);
    Animal animal = mock(Animal.class);

    when(applicationRepository.findById(15L)).thenReturn(Optional.of(application));
    when(userRepository.findById(1L)).thenReturn(Optional.of(user));
    when(animalRepository.findById(7L)).thenReturn(Optional.of(animal));

    when(user.getEmail()).thenReturn(EMAIL);
    when(animal.getName()).thenReturn("Rex");
  }
}
