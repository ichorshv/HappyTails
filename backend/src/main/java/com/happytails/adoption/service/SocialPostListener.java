package com.happytails.adoption.service;

import com.happytails.adoption.enums.AnimalStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Posts an animal on Facebook when it becomes available. Runs after the status change is saved, so
 * a Facebook error never undoes the change: it is only logged.
 */
@Component
public class SocialPostListener {

  private static final Logger log = LoggerFactory.getLogger(SocialPostListener.class);

  private final SocialPostService socialPostService;

  public SocialPostListener(SocialPostService socialPostService) {
    this.socialPostService = socialPostService;
  }

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void onStatusChanged(AnimalStatusChanged event) {
    if (event.newStatus() != AnimalStatus.AVAILABLE) {
      return;
    }
    try {
      socialPostService.publishAvailable(event.animalId());
    } catch (RuntimeException ex) {
      log.error("Facebook post for animal {} was not published", event.animalId(), ex);
    }
  }
}
