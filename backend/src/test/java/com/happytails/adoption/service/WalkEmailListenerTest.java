package com.happytails.adoption.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.User;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.UserRepository;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WalkEmailListenerTest {

  private static final Instant STARTS_AT = Instant.parse("2026-11-17T07:00:00Z");
  private static final long WALK_ID = 1L;
  private static final long USER_ID = 3L;
  private static final long ANIMAL_ID = 7L;

  private final UserRepository userRepository = mock(UserRepository.class);
  private final AnimalRepository animalRepository = mock(AnimalRepository.class);
  private final NotificationService notificationService = mock(NotificationService.class);
  private final WalkEmailListener listener =
      new WalkEmailListener(userRepository, animalRepository, notificationService);

  private void givenUserAndAnimalExist() {
    User user = mock(User.class);
    when(user.getEmail()).thenReturn("maria@example.com");
    when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

    Animal animal = mock(Animal.class);
    when(animal.getName()).thenReturn("Рекс");
    when(animalRepository.findById(ANIMAL_ID)).thenReturn(Optional.of(animal));
  }

  @Test
  @DisplayName("Booked walk sends WALK_BOOKED with the animal name and time")
  void bookedWalkSendsEmailWithAnimalNameAndTime() {
    givenUserAndAnimalExist();

    listener.onWalkBooked(new WalkBooked(WALK_ID, USER_ID, ANIMAL_ID, STARTS_AT));

    verify(notificationService)
        .send(
            "WALK_BOOKED",
            "maria@example.com",
            Map.of("animalName", "Рекс", "startsAt", STARTS_AT));
  }

  @Test
  @DisplayName("Cancelled walk sends the WALK_CANCELLED template")
  void cancelledWalkUsesTheCancelledTemplate() {
    givenUserAndAnimalExist();

    listener.onWalkCancelled(new WalkCancelled(WALK_ID, USER_ID, ANIMAL_ID, STARTS_AT));

    verify(notificationService)
        .send(
            "WALK_CANCELLED",
            "maria@example.com",
            Map.of("animalName", "Рекс", "startsAt", STARTS_AT));
  }

  @Test
  @DisplayName("No email is sent when the user is missing")
  void missingUserSkipsTheEmail() {
    when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

    listener.onWalkBooked(new WalkBooked(WALK_ID, USER_ID, ANIMAL_ID, STARTS_AT));

    verify(notificationService, never()).send(anyString(), anyString(), anyMap());
  }

  @Test
  @DisplayName("No email is sent when the animal is missing")
  void missingAnimalSkipsTheEmail() {
    User user = mock(User.class);
    when(user.getEmail()).thenReturn("maria@example.com");
    when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
    when(animalRepository.findById(ANIMAL_ID)).thenReturn(Optional.empty());

    listener.onWalkBooked(new WalkBooked(WALK_ID, USER_ID, ANIMAL_ID, STARTS_AT));

    verify(notificationService, never()).send(anyString(), anyString(), anyMap());
  }

  @Test
  @DisplayName("A failing email does not break the booking")
  void failedEmailDoesNotBreakTheBooking() {
    givenUserAndAnimalExist();
    doThrow(new RuntimeException("boom"))
        .when(notificationService)
        .send(anyString(), anyString(), anyMap());

    assertDoesNotThrow(
        () -> listener.onWalkBooked(new WalkBooked(WALK_ID, USER_ID, ANIMAL_ID, STARTS_AT)));
  }
}
