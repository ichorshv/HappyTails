package com.happytails.adoption.service;

import com.happytails.adoption.entity.EmailOutbox;
import com.happytails.adoption.enums.OutboxStatus;
import com.happytails.adoption.repository.EmailOutboxRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Every 30 seconds sends the emails waiting in the outbox and retries the ones that failed. */
@Component
public class OutboxProcessor {

  static final int MAX_ATTEMPTS = 5;
  private static final Duration BASE_DELAY = Duration.ofSeconds(30);
  private static final int MAX_ERROR_LENGTH = 1000;
  private static final Logger log = LoggerFactory.getLogger(OutboxProcessor.class);

  private final EmailOutboxRepository repository;
  private final EmailSender sender;
  private final Clock clock;

  public OutboxProcessor(EmailOutboxRepository repository, EmailSender sender, Clock clock) {
    this.repository = repository;
    this.sender = sender;
    this.clock = clock;
  }

  @Scheduled(fixedDelay = 30_000)
  @Transactional
  public void run() {
    processDue(Instant.now(clock));
  }

  /** Sends every pending email whose time has come. A failure of one does not stop the others. */
  public void processDue(Instant now) {
    List<EmailOutbox> due =
        repository.findTop50ByStatusAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(
            OutboxStatus.PENDING, now);
    for (EmailOutbox email : due) {
      try {
        sender.send(email.getTemplate(), email.getRecipient(), toParameters(email.getParameters()));
        email.markSent(now);
      } catch (RuntimeException e) {
        boolean giveUp = email.getAttempts() + 1 >= MAX_ATTEMPTS;
        Instant nextAttempt = now.plus(BASE_DELAY.multipliedBy(1L << email.getAttempts()));
        email.markFailed(describe(e), nextAttempt, giveUp);
        log.warn(
            "Email {} ({}) failed, attempt {}{}: {}",
            email.getId(),
            email.getTemplate(),
            email.getAttempts(),
            giveUp ? ", giving up" : "",
            e.getMessage());
      }
    }
  }

  /** The outbox keeps everything as text; the renderer expects Instants for dates. */
  static Map<String, Object> toParameters(Map<String, String> stored) {
    Map<String, Object> result = new HashMap<>();
    stored.forEach((key, value) -> result.put(key, instantOrText(value)));
    return result;
  }

  private static Object instantOrText(String value) {
    try {
      return Instant.parse(value);
    } catch (DateTimeParseException e) {
      return value;
    }
  }

  private static String describe(RuntimeException e) {
    String message = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    return message.length() > MAX_ERROR_LENGTH ? message.substring(0, MAX_ERROR_LENGTH) : message;
  }
}
