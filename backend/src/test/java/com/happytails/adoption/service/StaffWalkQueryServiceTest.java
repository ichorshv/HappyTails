package com.happytails.adoption.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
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
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class StaffWalkQueryServiceTest {

  private static final long USER_ID = 3L;
  private static final long ANIMAL_ID = 12L;
  private static final Instant START = Instant.parse("2026-11-12T08:00:00Z");
  private static final Instant END = Instant.parse("2026-11-12T09:00:00Z");

  private final WalkRepository walkRepository = mock(WalkRepository.class);
  private final AnimalRepository animalRepository = mock(AnimalRepository.class);
  private final UserRepository userRepository = mock(UserRepository.class);
  private final StaffWalkQueryService service =
      new StaffWalkQueryService(walkRepository, animalRepository, userRepository);

  private Walk walk() {
    Walk walk =
        new Walk(15L, ANIMAL_ID, USER_ID, START, END, Instant.parse("2026-11-01T10:00:00Z"));
    ReflectionTestUtils.setField(walk, "id", 40L);
    return walk;
  }

  @Test
  @DisplayName("Returns booked walks with the animal name and the applicant")
  void returnsBookedWalksWithAnimalAndApplicant() {
    when(walkRepository.findByStatusOrderByStartsAt(WalkStatus.BOOKED)).thenReturn(List.of(walk()));

    Animal animal = mock(Animal.class);
    when(animal.getId()).thenReturn(ANIMAL_ID);
    when(animal.getName()).thenReturn("Рекс");
    when(animalRepository.findAllById(Set.of(ANIMAL_ID))).thenReturn(List.of(animal));

    User user = mock(User.class);
    when(user.getId()).thenReturn(USER_ID);
    when(user.getFullName()).thenReturn("Мария Иванова");
    when(user.getEmail()).thenReturn("maria@example.com");
    when(userRepository.findAllById(Set.of(USER_ID))).thenReturn(List.of(user));

    List<StaffWalkResponse> result = service.findBookedWalks();

    assertEquals(1, result.size());
    StaffWalkResponse response = result.get(0);
    assertEquals(40L, response.id());
    assertEquals(15L, response.applicationId());
    assertEquals(ANIMAL_ID, response.animal().id());
    assertEquals("Рекс", response.animal().name());
    assertEquals(USER_ID, response.applicant().id());
    assertEquals("Мария Иванова", response.applicant().name());
    assertEquals("maria@example.com", response.applicant().email());
    assertEquals(START, response.startsAt());
    assertEquals(END, response.endsAt());
    assertEquals(WalkStatus.BOOKED, response.status());
  }

  @Test
  @DisplayName("Does not fail when the applicant is missing")
  void missingApplicantGivesNullNameAndEmail() {
    when(walkRepository.findByStatusOrderByStartsAt(WalkStatus.BOOKED)).thenReturn(List.of(walk()));
    when(animalRepository.findAllById(Set.of(ANIMAL_ID))).thenReturn(List.of());
    when(userRepository.findAllById(Set.of(USER_ID))).thenReturn(List.of());

    StaffWalkResponse response = service.findBookedWalks().get(0);

    assertNull(response.applicant().name());
    assertNull(response.applicant().email());
  }

  @Test
  @DisplayName("Returns an empty list when there are no booked walks")
  void returnsEmptyListWithoutWalks() {
    when(walkRepository.findByStatusOrderByStartsAt(WalkStatus.BOOKED)).thenReturn(List.of());

    assertTrue(service.findBookedWalks().isEmpty());
  }
}
