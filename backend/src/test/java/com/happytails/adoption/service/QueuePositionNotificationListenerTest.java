package com.happytails.adoption.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.Application;
import com.happytails.adoption.entity.User;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.ApplicationRepository;
import com.happytails.adoption.repository.UserRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class QueuePositionNotificationListenerTest {

  private ApplicationRepository applicationRepository;
  private UserRepository userRepository;
  private AnimalRepository animalRepository;
  private NotificationService notificationService;
  private QueuePositionNotificationListener listener;

  @BeforeEach
  void setUp() {
    applicationRepository = mock(ApplicationRepository.class);
    userRepository = mock(UserRepository.class);
    animalRepository = mock(AnimalRepository.class);
    notificationService = mock(NotificationService.class);

    listener =
        new QueuePositionNotificationListener(
            applicationRepository, userRepository, animalRepository, notificationService);
  }

  @Test
  void sendsEmailWhenPositionChanges() {
    Application first = application(15L, ApplicationStatus.YOUR_TURN, 1L);
    Application second = application(18L, ApplicationStatus.WAITING, 2L);

    givenQueue(List.of(first, second));
    givenRecipient(2L, "second@example.com");

    listener.onQueuePositionsChanged(new QueuePositionsChanged(7L, Map.of(15L, 2, 18L, 3)));

    verify(notificationService)
        .send(
            "QUEUE_POSITION_UPDATED",
            "second@example.com",
            Map.of("applicationId", 18L, "animalName", "Rex", "position", 2));
  }

  @Test
  void unchangedPositionDoesNotSendEmail() {
    Application waiting = application(18L, ApplicationStatus.WAITING, 2L);

    givenQueue(List.of(waiting));

    listener.onQueuePositionsChanged(new QueuePositionsChanged(7L, Map.of(18L, 1)));

    verifyNoInteractions(notificationService);
  }

  @Test
  void yourTurnCandidateDoesNotReceivePositionEmail() {
    Application first = application(15L, ApplicationStatus.YOUR_TURN, 1L);

    givenQueue(List.of(first));

    listener.onQueuePositionsChanged(new QueuePositionsChanged(7L, Map.of(15L, 2)));

    verifyNoInteractions(notificationService);
  }

  @Test
  void newCandidateWithoutPreviousPositionIsIgnored() {
    Application waiting = application(18L, ApplicationStatus.WAITING, 2L);

    givenQueue(List.of(waiting));

    listener.onQueuePositionsChanged(new QueuePositionsChanged(7L, Map.of()));

    verifyNoInteractions(notificationService);
  }

  @Test
  void emailFailureDoesNotInterruptProcessing() {
    Application first = application(15L, ApplicationStatus.WAITING, 1L);
    Application second = application(18L, ApplicationStatus.WAITING, 2L);

    givenQueue(List.of(first, second));
    givenRecipient(1L, "first@example.com");
    givenRecipient(2L, "second@example.com");

    doThrow(new RuntimeException("Email provider unavailable"))
        .when(notificationService)
        .send(
            "QUEUE_POSITION_UPDATED",
            "first@example.com",
            Map.of("applicationId", 15L, "animalName", "Rex", "position", 1));

    assertDoesNotThrow(
        () ->
            listener.onQueuePositionsChanged(
                new QueuePositionsChanged(7L, Map.of(15L, 2, 18L, 3))));

    verify(notificationService)
        .send(
            "QUEUE_POSITION_UPDATED",
            "second@example.com",
            Map.of("applicationId", 18L, "animalName", "Rex", "position", 2));
  }

  private Application application(Long id, ApplicationStatus status, Long applicantId) {
    Application application = mock(Application.class);

    when(application.getId()).thenReturn(id);
    when(application.getStatus()).thenReturn(status);

    if (status == ApplicationStatus.WAITING) {
      when(application.getApplicantId()).thenReturn(applicantId);
    }

    return application;
  }

  private void givenQueue(List<Application> applications) {
    when(applicationRepository.findByAnimalIdAndStatusInOrderBySubmittedAtAscIdAsc(
            eq(7L), anyCollection()))
        .thenReturn(applications);

    Animal animal = mock(Animal.class);
    when(animal.getName()).thenReturn("Rex");

    when(animalRepository.findById(7L)).thenReturn(Optional.of(animal));
  }

  private void givenRecipient(Long userId, String email) {
    User user = mock(User.class);
    when(user.getEmail()).thenReturn(email);

    when(userRepository.findById(userId)).thenReturn(Optional.of(user));
  }
}
