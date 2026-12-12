package com.happytails.adoption.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.happytails.adoption.entity.Application;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.repository.ApplicationRepository;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class StaffApplicationDecisionServiceTest {

  private ApplicationRepository applicationRepository;
  private StatusTransitionService statusTransitionService;
  private AnimalStatusService animalStatusService;

  private StaffApplicationDecisionService service;

  @BeforeEach
  void setUp() {
    applicationRepository = mock(ApplicationRepository.class);
    statusTransitionService = mock(StatusTransitionService.class);
    animalStatusService = mock(AnimalStatusService.class);

    service =
        new StaffApplicationDecisionService(
            applicationRepository, statusTransitionService, animalStatusService);
  }

  @Test
  void approvingApplicationReservesAnimal() {
    Application application = createApplication();
    application.setStatus(ApplicationStatus.APPROVED);

    when(statusTransitionService.changeStatus(1L, ApplicationStatus.APPROVED))
        .thenReturn(application);

    Application result = service.approve(1L);

    assertSame(application, result);

    verify(statusTransitionService).changeStatus(1L, ApplicationStatus.APPROVED);

    verify(animalStatusService).markReserved(5L);
  }

  @Test
  void rejectingApplicationSavesReason() {
    Application application = createApplication();

    when(statusTransitionService.changeStatus(1L, ApplicationStatus.REJECTED))
        .thenReturn(application);

    when(applicationRepository.save(application)).thenReturn(application);

    Application result = service.reject(1L, "Applicant does not meet requirements");

    assertSame(application, result);
    assertEquals("Applicant does not meet requirements", application.getRejectionReason());

    verify(statusTransitionService).changeStatus(1L, ApplicationStatus.REJECTED);
    verify(applicationRepository).save(application);

    verifyNoInteractions(animalStatusService);
  }

  @Test
  void completingApplicationMarksAnimalAdopted() {
    Application application = createApplication();
    application.setStatus(ApplicationStatus.COMPLETED);

    when(statusTransitionService.changeStatus(1L, ApplicationStatus.COMPLETED))
        .thenReturn(application);

    Application result = service.complete(1L);

    assertSame(application, result);
    verify(animalStatusService).markAdopted(5L);
  }

  @Test
  void approvingApplicationKeepsOtherApplicationsInTheQueue() {
    Application approved = createApplication();
    approved.setStatus(ApplicationStatus.APPROVED);

    when(statusTransitionService.changeStatus(1L, ApplicationStatus.APPROVED)).thenReturn(approved);

    service.approve(1L);

    verify(statusTransitionService, never())
        .changeStatus(anyLong(), eq(ApplicationStatus.REJECTED));
  }

  @Test
  void completingApplicationRejectsOtherPendingApplicationsForTheAnimal() {
    Application completed = createApplication();
    completed.setStatus(ApplicationStatus.COMPLETED);
    Application waiting = createApplication();
    Application submitted = createApplication();
    ReflectionTestUtils.setField(waiting, "id", 2L);
    ReflectionTestUtils.setField(submitted, "id", 3L);

    when(statusTransitionService.changeStatus(1L, ApplicationStatus.COMPLETED))
        .thenReturn(completed);
    when(applicationRepository.findByAnimalIdAndStatusInOrderBySubmittedAtAscIdAsc(
            5L, EnumSet.of(ApplicationStatus.SUBMITTED, ApplicationStatus.WAITING)))
        .thenReturn(List.of(waiting, submitted));
    when(statusTransitionService.changeStatus(2L, ApplicationStatus.REJECTED)).thenReturn(waiting);
    when(statusTransitionService.changeStatus(3L, ApplicationStatus.REJECTED))
        .thenReturn(submitted);

    service.complete(1L);

    verify(statusTransitionService).changeStatus(2L, ApplicationStatus.REJECTED);
    verify(statusTransitionService).changeStatus(3L, ApplicationStatus.REJECTED);
    assertEquals(
        StaffApplicationDecisionService.ANIMAL_ADOPTED_REASON, waiting.getRejectionReason());
    assertEquals(
        StaffApplicationDecisionService.ANIMAL_ADOPTED_REASON, submitted.getRejectionReason());
    verify(applicationRepository).save(waiting);
    verify(applicationRepository).save(submitted);
  }

  @Test
  void invalidApprovalDoesNotReserveAnimal() {
    when(statusTransitionService.changeStatus(1L, ApplicationStatus.APPROVED))
        .thenThrow(new IllegalArgumentException("Invalid application status transition"));

    assertThrows(IllegalArgumentException.class, () -> service.approve(1L));

    verifyNoInteractions(animalStatusService);
  }

  @Test
  void invalidCompletionDoesNotMarkAnimalAdopted() {
    when(statusTransitionService.changeStatus(1L, ApplicationStatus.COMPLETED))
        .thenThrow(new IllegalArgumentException("Invalid application status transition"));

    assertThrows(IllegalArgumentException.class, () -> service.complete(1L));

    verifyNoInteractions(animalStatusService);
  }

  private Application createApplication() {
    return new Application(
        10L, 5L, "Test Street", "Sofia", "Sofia", Instant.parse("2026-11-28T10:00:00Z"));
  }
}
