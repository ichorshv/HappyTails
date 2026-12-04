package com.happytails.adoption.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.happytails.adoption.dto.MyWalkResponse;
import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.Walk;
import com.happytails.adoption.enums.WalkStatus;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.WalkRepository;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class WalkQueryServiceTest {

  private static final long USER_ID = 3L;
  private static final long ANIMAL_ID = 12L;
  private static final Instant START = Instant.parse("2026-11-12T08:00:00Z");
  private static final Instant END = Instant.parse("2026-11-12T09:00:00Z");

  private final WalkRepository walkRepository = mock(WalkRepository.class);
  private final AnimalRepository animalRepository = mock(AnimalRepository.class);
  private final CurrentUserService currentUserService = mock(CurrentUserService.class);
  private final WalkQueryService service =
      new WalkQueryService(walkRepository, animalRepository, currentUserService);

  @BeforeEach
  void setUp() {
    when(currentUserService.getCurrentUserId()).thenReturn(USER_ID);
  }

  @Test
  @DisplayName("Returns the booked walks of the logged in applicant with the animal name")
  void returnsOwnWalksWithAnimalName() {
    Walk walk =
        new Walk(15L, ANIMAL_ID, USER_ID, START, END, Instant.parse("2026-11-01T10:00:00Z"));
    ReflectionTestUtils.setField(walk, "id", 40L);
    when(walkRepository.findByApplicantIdAndStatusOrderByStartsAt(USER_ID, WalkStatus.BOOKED))
        .thenReturn(List.of(walk));

    Animal animal = mock(Animal.class);
    when(animal.getId()).thenReturn(ANIMAL_ID);
    when(animal.getName()).thenReturn("Рекс");
    when(animalRepository.findAllById(Set.of(ANIMAL_ID))).thenReturn(List.of(animal));

    List<MyWalkResponse> result = service.findMyWalks();

    assertEquals(1, result.size());
    MyWalkResponse response = result.get(0);
    assertEquals(40L, response.id());
    assertEquals(15L, response.applicationId());
    assertEquals(ANIMAL_ID, response.animal().id());
    assertEquals("Рекс", response.animal().name());
    assertEquals(START, response.startsAt());
    assertEquals(END, response.endsAt());
    assertEquals(WalkStatus.BOOKED, response.status());
    verify(walkRepository).findByApplicantIdAndStatusOrderByStartsAt(USER_ID, WalkStatus.BOOKED);
  }

  @Test
  @DisplayName("Returns an empty list when the applicant has no walks")
  void returnsEmptyListWithoutWalks() {
    when(walkRepository.findByApplicantIdAndStatusOrderByStartsAt(USER_ID, WalkStatus.BOOKED))
        .thenReturn(List.of());

    assertTrue(service.findMyWalks().isEmpty());
  }
}
