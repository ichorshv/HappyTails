package com.happytails.adoption.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.happytails.adoption.entity.Walk;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.enums.WalkStatus;
import com.happytails.adoption.repository.WalkRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class WalkReleaseListenerTest {

  private static final long APPLICATION_ID = 15L;
  private static final long ANIMAL_ID = 7L;
  private static final Instant START = Instant.parse("2026-11-17T07:00:00Z");

  private final WalkRepository walkRepository = mock(WalkRepository.class);
  private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
  private final WalkReleaseListener listener =
      new WalkReleaseListener(walkRepository, eventPublisher);

  private Walk bookedWalk() {
    Walk walk =
        new Walk(APPLICATION_ID, ANIMAL_ID, 3L, START, START.plusSeconds(3600), Instant.EPOCH);
    walk.setStatus(WalkStatus.BOOKED);
    when(walkRepository.findByApplicationIdAndStatus(APPLICATION_ID, WalkStatus.BOOKED))
        .thenReturn(Optional.of(walk));
    return walk;
  }

  private ApplicationStatusChanged change(ApplicationStatus from, ApplicationStatus to) {
    return new ApplicationStatusChanged(APPLICATION_ID, ANIMAL_ID, from, to);
  }

  @Test
  @DisplayName("Rejected, withdrawn or expired application frees its booked walk")
  void releasesWalkWhenApplicationEnds() {
    for (ApplicationStatus end :
        List.of(
            ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN, ApplicationStatus.EXPIRED)) {
      Walk walk = bookedWalk();

      listener.onApplicationStatusChanged(change(ApplicationStatus.WALK_SCHEDULED, end));

      assertEquals(WalkStatus.CANCELLED, walk.getStatus(), "status after " + end);
      verify(walkRepository).save(walk);
    }
  }

  @Test
  @DisplayName("Releasing a walk publishes WalkCancelled so the applicant is emailed")
  void publishesWalkCancelledWhenWalkIsReleased() {
    for (ApplicationStatus end :
        List.of(
            ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN, ApplicationStatus.EXPIRED)) {
      reset(eventPublisher);
      Walk walk = bookedWalk();

      listener.onApplicationStatusChanged(change(ApplicationStatus.WALK_SCHEDULED, end));

      verify(eventPublisher)
          .publishEvent(
              new WalkCancelled(
                  walk.getId(), walk.getApplicantId(), walk.getAnimalId(), walk.getStartsAt()));
    }
  }

  @Test
  @DisplayName("Other status changes leave the walk alone")
  void ignoresOtherTransitions() {
    Walk walk = bookedWalk();

    listener.onApplicationStatusChanged(
        change(ApplicationStatus.WALK_SCHEDULED, ApplicationStatus.APPROVED));
    listener.onApplicationStatusChanged(
        change(ApplicationStatus.YOUR_TURN, ApplicationStatus.REJECTED));

    assertEquals(WalkStatus.BOOKED, walk.getStatus());
    verify(walkRepository, never()).save(any());
    verifyNoInteractions(eventPublisher);
  }

  @Test
  @DisplayName("Nothing happens when the application has no booked walk")
  void noWalkNoChange() {
    when(walkRepository.findByApplicationIdAndStatus(APPLICATION_ID, WalkStatus.BOOKED))
        .thenReturn(Optional.empty());

    listener.onApplicationStatusChanged(
        change(ApplicationStatus.WALK_SCHEDULED, ApplicationStatus.REJECTED));

    verify(walkRepository, never()).save(any());
    verifyNoInteractions(eventPublisher);
  }
}
