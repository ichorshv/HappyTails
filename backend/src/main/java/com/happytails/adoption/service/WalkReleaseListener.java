package com.happytails.adoption.service;

import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.enums.WalkStatus;
import com.happytails.adoption.repository.WalkRepository;
import java.util.EnumSet;
import java.util.Set;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Frees the booked walk when its application is rejected, withdrawn or expired. */
@Component
public class WalkReleaseListener {

  private static final Set<ApplicationStatus> RELEASING =
      EnumSet.of(
          ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN, ApplicationStatus.EXPIRED);

  private final WalkRepository walkRepository;

  public WalkReleaseListener(WalkRepository walkRepository) {
    this.walkRepository = walkRepository;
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
            });
  }
}
