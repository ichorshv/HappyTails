package com.happytails.adoption.service;

import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.enums.WalkStatus;
import com.happytails.adoption.repository.WalkRepository;
import java.util.EnumSet;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Frees the booked walk when its application is rejected, withdrawn or expired, and publishes
 * {@link WalkCancelled} so the applicant gets the cancellation email.
 */
@Component
public class WalkReleaseListener {

  private static final Set<ApplicationStatus> RELEASING =
      EnumSet.of(
          ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN, ApplicationStatus.EXPIRED);

  private final WalkRepository walkRepository;
  private final ApplicationEventPublisher eventPublisher;

  public WalkReleaseListener(
      WalkRepository walkRepository, ApplicationEventPublisher eventPublisher) {
    this.walkRepository = walkRepository;
    this.eventPublisher = eventPublisher;
  }

  @EventListener
  public void onApplicationStatusChanged(ApplicationStatusChanged event) {
    if (event.oldStatus() != ApplicationStatus.WALK_SCHEDULED
        || !RELEASING.contains(event.newStatus())) {
      return;
    }

    walkRepository
        .findByApplicationIdAndStatus(event.applicationId(), WalkStatus.BOOKED)
        .ifPresent(
            walk -> {
              walk.setStatus(WalkStatus.CANCELLED);
              walkRepository.save(walk);
              eventPublisher.publishEvent(
                  new WalkCancelled(
                      walk.getId(), walk.getApplicantId(), walk.getAnimalId(), walk.getStartsAt()));
            });
  }
}
