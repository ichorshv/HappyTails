package com.happytails.adoption.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.happytails.adoption.dto.StaffWalkResponse;
import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.User;
import com.happytails.adoption.entity.Walk;
import com.happytails.adoption.enums.WalkStatus;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.UserRepository;
import com.happytails.adoption.repository.WalkRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StaffWalkQueryServiceTest {

  private static final Long WALK_ID = 40L;
  private static final Long APPLICATION_ID = 15L;
  private static final Long ANIMAL_ID = 12L;
  private static final Long USER_ID = 7L;
  private static final Instant START = Instant.parse("2026-11-12T08:00:00Z");
  private static final Instant END = Instant.parse("2026-11-12T09:00:00Z");
  private static final LocalDate DAY = LocalDate.of(2026, 11, 12);

  @Mock private WalkRepository walkRepository;
  @Mock private AnimalRepository animalRepository;
  @Mock private UserRepository userRepository;

  @InjectMocks private StaffWalkQueryService service;

  @Test
  @DisplayName("Returns the walk with the animal and the applicant")
  void returnsWalkWithAnimalAndApplicant() {
    Walk walk = walk();
    Animal animal = mock(Animal.class);
    when(animal.getId()).thenReturn(ANIMAL_ID);
    when(animal.getName()).thenReturn("Рекс");
    User user = mock(User.class);
    when(user.getId()).thenReturn(USER_ID);
    when(user.getFullName()).thenReturn("Мария Иванова");
    when(walkRepository.findByStatusAndStartsAtGreaterThanEqualAndStartsAtLessThanOrderByStartsAt(
            WalkStatus.BOOKED,
            Instant.parse("2026-11-11T22:00:00Z"),
            Instant.parse("2026-11-12T22:00:00Z")))
        .thenReturn(List.of(walk));
    when(animalRepository.findAllById(Set.of(ANIMAL_ID))).thenReturn(List.of(animal));
    when(userRepository.findAllById(Set.of(USER_ID))).thenReturn(List.of(user));

    StaffWalkResponse response = service.findWalksOn(DAY).get(0);

    assertEquals(WALK_ID, response.id());
    assertEquals(APPLICATION_ID, response.applicationId());
    assertEquals("Рекс", response.animal().name());
    assertEquals("Мария Иванова", response.applicant().fullName());
    assertEquals(START, response.startsAt());
    assertEquals(END, response.endsAt());
    assertEquals(WalkStatus.BOOKED, response.status());
  }

  @Test
  @DisplayName("Does not fail when the applicant account is missing")
  void missingApplicantGivesNullName() {
    Walk walk = walk();
    when(walkRepository.findByStatusAndStartsAtGreaterThanEqualAndStartsAtLessThanOrderByStartsAt(
            WalkStatus.BOOKED,
            Instant.parse("2026-11-11T22:00:00Z"),
            Instant.parse("2026-11-12T22:00:00Z")))
        .thenReturn(List.of(walk));
    when(animalRepository.findAllById(Set.of(ANIMAL_ID))).thenReturn(List.of());
    when(userRepository.findAllById(Set.of(USER_ID))).thenReturn(List.of());

    StaffWalkResponse response = service.findWalksOn(DAY).get(0);

    assertNull(response.applicant().fullName());
  }

  @Test
  @DisplayName("Returns an empty list for a day without walks")
  void returnsEmptyListWithoutWalks() {
    when(walkRepository.findByStatusAndStartsAtGreaterThanEqualAndStartsAtLessThanOrderByStartsAt(
            WalkStatus.BOOKED,
            Instant.parse("2026-11-11T22:00:00Z"),
            Instant.parse("2026-11-12T22:00:00Z")))
        .thenReturn(List.of());

    assertTrue(service.findWalksOn(DAY).isEmpty());
  }

  @Test
  @DisplayName("In summer the day starts at 21:00 UTC (Bulgarian summer time)")
  void summerDayUsesBulgarianSummerTime() {
    service.findWalksOn(LocalDate.of(2026, 7, 1));

    verify(walkRepository)
        .findByStatusAndStartsAtGreaterThanEqualAndStartsAtLessThanOrderByStartsAt(
            WalkStatus.BOOKED,
            Instant.parse("2026-06-30T21:00:00Z"),
            Instant.parse("2026-07-01T21:00:00Z"));
  }

  private Walk walk() {
    Walk walk = mock(Walk.class);
    when(walk.getId()).thenReturn(WALK_ID);
    when(walk.getApplicationId()).thenReturn(APPLICATION_ID);
    when(walk.getAnimalId()).thenReturn(ANIMAL_ID);
    when(walk.getApplicantId()).thenReturn(USER_ID);
    when(walk.getStartsAt()).thenReturn(START);
    when(walk.getEndsAt()).thenReturn(END);
    when(walk.getStatus()).thenReturn(WalkStatus.BOOKED);
    return walk;
  }
}
