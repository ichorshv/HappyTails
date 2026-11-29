package com.happytails.adoption.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.happytails.adoption.dto.Coordinates;
import com.happytails.adoption.entity.Application;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.exception.GeocodingUnavailableException;
import com.happytails.adoption.repository.ApplicationRepository;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class PendingAddressCheckServiceTest {

  @Mock private ApplicationRepository applicationRepository;
  @Mock private GeocodingService geocodingService;
  @Mock private ApplicationQueueEntryService queueEntryService;
  @Mock private StatusTransitionService statusTransitionService;
  @Mock private DistanceCheckService distanceCheckService;

  private PendingAddressCheckService service;

  @BeforeEach
  void setUp() {
    service =
        new PendingAddressCheckService(
            applicationRepository,
            geocodingService,
            queueEntryService,
            statusTransitionService,
            distanceCheckService);
  }

  @Test
  @DisplayName("A found address is saved with its coordinates and the application enters the queue")
  void foundAddressEntersTheQueue() {
    Application application = submittedApplication(15L);
    when(applicationRepository.findById(15L)).thenReturn(Optional.of(application));
    when(geocodingService.geocode("ул. Витоша 10, София, България"))
        .thenReturn(Optional.of(new Coordinates(42.6977, 23.3219)));
    when(distanceCheckService.check(any(Coordinates.class), eqMunicipality()))
        .thenReturn(new DistanceCheckService.Result(12.4, true, 50));

    service.checkAddress(15L);

    assertEquals(42.6977, application.getLatitude());
    assertEquals(23.3219, application.getLongitude());
    assertEquals(12.4, application.getDistanceKm());
    InOrder inOrder = inOrder(applicationRepository, queueEntryService);
    inOrder.verify(applicationRepository).saveAndFlush(application);
    inOrder.verify(queueEntryService).onApplicationValidated(15L);
  }

  @Test
  @DisplayName("An address that is not found rejects the application and saves the reason")
  void unknownAddressRejectsTheApplication() {
    Application application = submittedApplication(15L);
    when(applicationRepository.findById(15L)).thenReturn(Optional.of(application));
    when(geocodingService.geocode(anyString())).thenReturn(Optional.empty());
    when(statusTransitionService.changeStatus(15L, ApplicationStatus.REJECTED))
        .thenReturn(application);

    service.checkAddress(15L);

    assertEquals("Адресът не беше намерен на картата.", application.getRejectionReason());
    // The reason is set after the status change, so it must be saved after it too.
    InOrder inOrder = inOrder(statusTransitionService, applicationRepository);
    inOrder.verify(statusTransitionService).changeStatus(15L, ApplicationStatus.REJECTED);
    inOrder.verify(applicationRepository).save(application);
    verifyNoInteractions(queueEntryService, distanceCheckService);
  }

  @Test
  @DisplayName("An address that is too far rejects the application with an explanation")
  void tooFarAddressRejectsTheApplication() {
    Application application = submittedApplication(15L);
    when(applicationRepository.findById(15L)).thenReturn(Optional.of(application));
    when(geocodingService.geocode(anyString()))
        .thenReturn(Optional.of(new Coordinates(42.1354, 24.7453)));
    DistanceCheckService.Result tooFar = new DistanceCheckService.Result(132.5, false, 50);
    when(distanceCheckService.check(any(Coordinates.class), eqMunicipality())).thenReturn(tooFar);
    when(statusTransitionService.changeStatus(15L, ApplicationStatus.REJECTED))
        .thenReturn(application);

    service.checkAddress(15L);

    assertEquals(tooFar.tooFarMessage(), application.getRejectionReason());
    assertEquals(null, application.getLatitude());
    InOrder inOrder = inOrder(statusTransitionService, applicationRepository);
    inOrder.verify(statusTransitionService).changeStatus(15L, ApplicationStatus.REJECTED);
    inOrder.verify(applicationRepository).save(application);
    verify(applicationRepository, never()).saveAndFlush(any());
    verifyNoInteractions(queueEntryService);
  }

  @Test
  @DisplayName("When geocoding is still unavailable nothing changes and the error is passed on")
  void unavailableGeocodingChangesNothing() {
    Application application = submittedApplication(15L);
    when(applicationRepository.findById(15L)).thenReturn(Optional.of(application));
    when(geocodingService.geocode(anyString()))
        .thenThrow(new GeocodingUnavailableException("down", new RuntimeException()));

    assertThrows(GeocodingUnavailableException.class, () -> service.checkAddress(15L));

    verify(applicationRepository, never()).saveAndFlush(any());
    verifyNoInteractions(queueEntryService, statusTransitionService, distanceCheckService);
  }

  @Test
  @DisplayName("An application that is no longer SUBMITTED is skipped")
  void skipsApplicationThatIsNotSubmitted() {
    Application application = submittedApplication(15L);
    application.setStatus(ApplicationStatus.WITHDRAWN);
    when(applicationRepository.findById(15L)).thenReturn(Optional.of(application));

    service.checkAddress(15L);

    verifyNoInteractions(
        geocodingService, queueEntryService, statusTransitionService, distanceCheckService);
  }

  @Test
  @DisplayName("An application that already has coordinates is skipped")
  void skipsApplicationWithCoordinates() {
    Application application = submittedApplication(15L);
    application.setCoordinates(42.0, 23.0);
    when(applicationRepository.findById(15L)).thenReturn(Optional.of(application));

    service.checkAddress(15L);

    verifyNoInteractions(
        geocodingService, queueEntryService, statusTransitionService, distanceCheckService);
  }

  @Test
  @DisplayName("An unknown application id is skipped")
  void skipsUnknownApplication() {
    when(applicationRepository.findById(99L)).thenReturn(Optional.empty());

    service.checkAddress(99L);

    verifyNoInteractions(
        geocodingService, queueEntryService, statusTransitionService, distanceCheckService);
  }

  private static String eqMunicipality() {
    return org.mockito.ArgumentMatchers.eq("Столична");
  }

  private Application submittedApplication(Long id) {
    Application application =
        new Application(1L, 7L, "ул. Витоша 10", "София", "Столична", Instant.now());
    ReflectionTestUtils.setField(application, "id", id);
    return application;
  }
}
