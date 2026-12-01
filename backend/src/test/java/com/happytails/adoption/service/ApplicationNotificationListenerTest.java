package com.happytails.adoption.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.Application;
import com.happytails.adoption.entity.User;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.enums.Role;
import com.happytails.adoption.exception.NotificationDeliveryException;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.ApplicationRepository;
import com.happytails.adoption.repository.UserRepository;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ApplicationNotificationListenerTest {

  private static final String EMAIL = "maria@example.com";

  @Mock private ApplicationRepository applicationRepository;
  @Mock private UserRepository userRepository;
  @Mock private AnimalRepository animalRepository;
  @Mock private QueueService queueService;
  @Mock private NotificationService notificationService;

  private ApplicationNotificationListener listener;

  @BeforeEach
  void setUp() {
    listener =
        new ApplicationNotificationListener(
            applicationRepository,
            userRepository,
            animalRepository,
            queueService,
            notificationService);
  }

  @Test
  @DisplayName("The first applicant gets the confirmation with number and position 1")
  void confirmationForYourTurn() {
    givenApplication(15L, null);
    when(queueService.getQueuePosition(15L)).thenReturn(1);

    listener.onApplicationStatusChanged(
        changed(ApplicationStatus.SUBMITTED, ApplicationStatus.YOUR_TURN));

    verify(notificationService)
        .send(
            "APPLICATION_RECEIVED",
            EMAIL,
            Map.of("animalName", "Рекс", "applicationId", 15L, "position", 1));
  }

  @Test
  @DisplayName("An applicant with someone ahead gets the confirmation with his position")
  void confirmationForWaiting() {
    givenApplication(15L, null);
    when(queueService.getQueuePosition(15L)).thenReturn(3);

    listener.onApplicationStatusChanged(
        changed(ApplicationStatus.SUBMITTED, ApplicationStatus.WAITING));

    verify(notificationService)
        .send(
            "APPLICATION_RECEIVED",
            EMAIL,
            Map.of("animalName", "Рекс", "applicationId", 15L, "position", 3));
  }

  @Test
  @DisplayName("A rejected address check sends the refusal with the reason")
  void refusalWithReason() {
    givenApplication(15L, "Адресът не беше намерен на картата.");

    listener.onApplicationStatusChanged(
        changed(ApplicationStatus.SUBMITTED, ApplicationStatus.REJECTED));

    verify(notificationService)
        .send(
            "APPLICATION_REJECTED",
            EMAIL,
            Map.of(
                "animalName",
                "Рекс",
                "applicationId",
                15L,
                "reason",
                "Адресът не беше намерен на картата."));
  }

  @Test
  @DisplayName("A refusal without a saved reason still has a text")
  void refusalWithoutReason() {
    givenApplication(15L, null);

    listener.onApplicationStatusChanged(
        changed(ApplicationStatus.SUBMITTED, ApplicationStatus.REJECTED));

    verify(notificationService)
        .send(
            "APPLICATION_REJECTED",
            EMAIL,
            Map.of(
                "animalName",
                "Рекс",
                "applicationId",
                15L,
                "reason",
                "Заявлението не премина проверката."));
  }

  @Test
  @DisplayName("A refusal by the staff is not announced here")
  void staffRefusalIsIgnored() {
    listener.onApplicationStatusChanged(
        changed(ApplicationStatus.WAITING, ApplicationStatus.REJECTED));

    verifyNoInteractions(notificationService, applicationRepository);
  }

  @Test
  @DisplayName("Other moves of a new application send nothing")
  void otherMovesAreIgnored() {
    listener.onApplicationStatusChanged(
        changed(ApplicationStatus.SUBMITTED, ApplicationStatus.WITHDRAWN));
    listener.onApplicationStatusChanged(
        changed(ApplicationStatus.YOUR_TURN, ApplicationStatus.WALK_SCHEDULED));

    verifyNoInteractions(notificationService, applicationRepository);
  }

  @Test
  @DisplayName("A failed email does not throw")
  void failedEmailIsOnlyLogged() {
    givenApplication(15L, null);
    when(queueService.getQueuePosition(15L)).thenReturn(1);
    doThrow(new NotificationDeliveryException("down", new RuntimeException()))
        .when(notificationService)
        .send(anyString(), anyString(), anyMap());

    assertDoesNotThrow(
        () ->
            listener.onApplicationStatusChanged(
                changed(ApplicationStatus.SUBMITTED, ApplicationStatus.YOUR_TURN)));
  }

  @Test
  @DisplayName("Nothing is sent when the applicant cannot be found")
  void missingApplicantSendsNothing() {
    Application application = application(15L, null);
    Animal animal = animal();
    when(applicationRepository.findById(15L)).thenReturn(Optional.of(application));
    when(userRepository.findById(1L)).thenReturn(Optional.empty());
    when(animalRepository.findById(7L)).thenReturn(Optional.of(animal));

    listener.onApplicationStatusChanged(
        changed(ApplicationStatus.SUBMITTED, ApplicationStatus.REJECTED));

    verify(notificationService, never()).send(any(), any(), any());
  }

  private void givenApplication(Long id, String rejectionReason) {
    Application application = application(id, rejectionReason);
    User user = new User(EMAIL, "hash", "Мария Иванова", Role.APPLICANT, Instant.now());
    Animal animal = animal();
    when(applicationRepository.findById(id)).thenReturn(Optional.of(application));
    when(userRepository.findById(1L)).thenReturn(Optional.of(user));
    when(animalRepository.findById(7L)).thenReturn(Optional.of(animal));
  }

  // The mock is created and stubbed here. Call this method BEFORE a when(...).thenReturn(...) line,
  // never inside it: a when(...) inside another when(...) causes UnfinishedStubbingException.
  private Animal animal() {
    Animal animal = mock(Animal.class);
    when(animal.getName()).thenReturn("Рекс");
    return animal;
  }

  private Application application(Long id, String rejectionReason) {
    Application application =
        new Application(1L, 7L, "ул. Витоша 10", "София", "Столична", Instant.now());
    ReflectionTestUtils.setField(application, "id", id);
    application.setRejectionReason(rejectionReason);
    return application;
  }

  private ApplicationStatusChanged changed(ApplicationStatus from, ApplicationStatus to) {
    return new ApplicationStatusChanged(15L, 7L, from, to);
  }
}
