package com.happytails.adoption.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.happytails.adoption.entity.Application;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.exception.ApiException;
import com.happytails.adoption.repository.ApplicationRepository;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class ApplicationWithdrawalServiceTest {

  private ApplicationRepository applicationRepository;
  private CurrentUserService currentUserService;
  private StatusTransitionService statusTransitionService;
  private AnimalStatusService animalStatusService;

  private ApplicationWithdrawalService service;

  @BeforeEach
  void setUp() {
    applicationRepository = mock(ApplicationRepository.class);
    currentUserService = mock(CurrentUserService.class);
    statusTransitionService = mock(StatusTransitionService.class);
    animalStatusService = mock(AnimalStatusService.class);

    service =
        new ApplicationWithdrawalService(
            applicationRepository,
            currentUserService,
            statusTransitionService,
            animalStatusService);

    when(currentUserService.getCurrentUserId()).thenReturn(10L);
  }

  @Test
  void ownerCanWithdrawWaitingApplication() {
    Application application = createApplication();
    application.setStatus(ApplicationStatus.WAITING);

    when(applicationRepository.findById(1L)).thenReturn(Optional.of(application));
    mockWithdrawal(application);

    Application result = service.withdraw(1L);

    assertEquals(ApplicationStatus.WITHDRAWN, result.getStatus());
    verify(statusTransitionService).changeStatus(1L, ApplicationStatus.WITHDRAWN);
    verifyNoInteractions(animalStatusService);
  }

  @Test
  void ownerCanWithdrawApprovedApplicationAndReleaseAnimal() {
    Application application = createApplication();
    application.setStatus(ApplicationStatus.APPROVED);

    when(applicationRepository.findById(1L)).thenReturn(Optional.of(application));
    mockWithdrawal(application);

    Application result = service.withdraw(1L);

    assertEquals(ApplicationStatus.WITHDRAWN, result.getStatus());
    verify(animalStatusService).markAvailable(5L);
  }

  @Test
  void anotherApplicantCannotWithdrawApplication() {
    Application application = createApplication();

    when(currentUserService.getCurrentUserId()).thenReturn(20L);
    when(applicationRepository.findById(1L)).thenReturn(Optional.of(application));

    ApiException exception = assertThrows(ApiException.class, () -> service.withdraw(1L));

    assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
    verifyNoInteractions(statusTransitionService, animalStatusService);
  }

  @Test
  void missingApplicationReturnsNotFound() {
    when(applicationRepository.findById(99L)).thenReturn(Optional.empty());

    ApiException exception = assertThrows(ApiException.class, () -> service.withdraw(99L));

    assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
    verifyNoInteractions(statusTransitionService, animalStatusService);
  }

  @Test
  void invalidWithdrawalDoesNotReleaseAnimal() {
    Application application = createApplication();
    application.setStatus(ApplicationStatus.APPROVED);

    when(applicationRepository.findById(1L)).thenReturn(Optional.of(application));
    when(statusTransitionService.changeStatus(1L, ApplicationStatus.WITHDRAWN))
        .thenThrow(
            new ApiException(
                HttpStatus.CONFLICT,
                "APPLICATION_INVALID_STATUS_TRANSITION",
                "Invalid application status transition."));

    assertThrows(ApiException.class, () -> service.withdraw(1L));

    verifyNoInteractions(animalStatusService);
  }

  private void mockWithdrawal(Application application) {
    when(statusTransitionService.changeStatus(1L, ApplicationStatus.WITHDRAWN))
        .thenAnswer(
            invocation -> {
              application.setStatus(ApplicationStatus.WITHDRAWN);
              return application;
            });
  }

  private Application createApplication() {
    return new Application(
        10L, 5L, "Test Street", "Sofia", "Sofia", Instant.parse("2026-11-28T10:00:00Z"));
  }
}
