package com.happytails.adoption.service;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Sends the welcome email after a registration is saved. A failed email does not undo the
 * registration: the account is already created when this runs.
 */
@Component
public class WelcomeEmailListener {

  static final String TEMPLATE = "USER_REGISTERED";

  private static final Logger log = LoggerFactory.getLogger(WelcomeEmailListener.class);

  private final NotificationService notificationService;

  public WelcomeEmailListener(NotificationService notificationService) {
    this.notificationService = notificationService;
  }

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void onUserRegistered(UserRegistered event) {
    try {
      notificationService.send(TEMPLATE, event.email(), Map.of("fullName", event.fullName()));
    } catch (RuntimeException ex) {
      log.warn("Welcome email for user {} was not sent: {}", event.userId(), ex.getMessage());
    }
  }
}
