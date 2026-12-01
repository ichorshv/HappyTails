package com.happytails.adoption.service;

import com.happytails.adoption.entity.EmailOutbox;
import com.happytails.adoption.repository.EmailOutboxRepository;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * The NotificationService used by business code. It does not send anything itself: it saves the
 * email in the outbox, in the same transaction as the change that caused it. OutboxProcessor sends
 * it later and retries on failure.
 */
@Service
public class OutboxNotificationService implements NotificationService {

  private final EmailOutboxRepository repository;

  public OutboxNotificationService(EmailOutboxRepository repository) {
    this.repository = repository;
  }

  @Override
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void send(String template, String recipient, Map<String, Object> parameters) {
    Map<String, String> text = new HashMap<>();
    if (parameters != null) {
      parameters.forEach(
          (key, value) -> {
            if (value != null) {
              text.put(key, value.toString());
            }
          });
    }
    repository.save(new EmailOutbox(template, recipient, text));
  }
}
