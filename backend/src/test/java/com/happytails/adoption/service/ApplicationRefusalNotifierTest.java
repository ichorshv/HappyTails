package com.happytails.adoption.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.User;
import com.happytails.adoption.enums.Role;
import com.happytails.adoption.exception.NotificationDeliveryException;
import com.happytails.adoption.repository.AnimalRepository;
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

@ExtendWith(MockitoExtension.class)
class ApplicationRefusalNotifierTest {

  private static final String EMAIL = "maria@example.com";
  private static final String REASON = "Вече имате активно заявление за това животно.";

  @Mock private UserRepository userRepository;
  @Mock private AnimalRepository animalRepository;
  @Mock private NotificationService notificationService;

  private ApplicationRefusalNotifier notifier;

  @BeforeEach
  void setUp() {
    notifier =
        new ApplicationRefusalNotifier(userRepository, animalRepository, notificationService);
  }

  @Test
  @DisplayName("The applicant gets the refusal email with the animal and the reason")
  void sendsTheRefusalEmail() {
    givenApplicantAndAnimal();

    notifier.notifyRefused(1L, 7L, REASON);

    verify(notificationService)
        .send("APPLICATION_REJECTED", EMAIL, Map.of("animalName", "Рекс", "reason", REASON));
  }

  @Test
  @DisplayName("Nothing is sent when the applicant cannot be found")
  void missingApplicantSendsNothing() {
    Animal animal = animal();
    when(userRepository.findById(1L)).thenReturn(Optional.empty());
    when(animalRepository.findById(7L)).thenReturn(Optional.of(animal));

    notifier.notifyRefused(1L, 7L, REASON);

    verify(notificationService, never()).send(any(), any(), any());
  }

  @Test
  @DisplayName("Nothing is sent when the animal cannot be found")
  void missingAnimalSendsNothing() {
    User user = new User(EMAIL, "hash", "Мария Иванова", Role.APPLICANT, Instant.now());
    when(userRepository.findById(1L)).thenReturn(Optional.of(user));
    when(animalRepository.findById(7L)).thenReturn(Optional.empty());

    notifier.notifyRefused(1L, 7L, REASON);

    verify(notificationService, never()).send(any(), any(), any());
  }

  @Test
  @DisplayName("A failed email does not throw, so the refusal itself is still shown")
  void failedEmailDoesNotThrow() {
    givenApplicantAndAnimal();
    doThrow(new NotificationDeliveryException("down", new RuntimeException()))
        .when(notificationService)
        .send(any(), any(), any());

    assertDoesNotThrow(() -> notifier.notifyRefused(1L, 7L, REASON));
  }

  private void givenApplicantAndAnimal() {
    User user = new User(EMAIL, "hash", "Мария Иванова", Role.APPLICANT, Instant.now());
    Animal animal = animal();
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
}
