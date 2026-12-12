package com.happytails.adoption.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.happytails.adoption.entity.EmailOutbox;
import com.happytails.adoption.enums.OutboxStatus;
import com.happytails.adoption.repository.EmailOutboxRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class OutboxProcessorTest {

  private static final Instant NOW = Instant.parse("2026-12-01T12:00:00Z");

  private final EmailOutboxRepository repository = mock(EmailOutboxRepository.class);
  private final EmailSender sender = mock(EmailSender.class);
  private final OutboxProcessor processor =
      new OutboxProcessor(repository, sender, Clock.fixed(NOW, ZoneOffset.UTC));

  private EmailOutbox pending(String recipient) {
    return new EmailOutbox(
        "WALK_BOOKED", recipient, Map.of("animalName", "Рекс", "startsAt", "2026-12-05T08:00:00Z"));
  }

  private void givenDue(EmailOutbox... emails) {
    when(repository.findTop50ByStatusAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(
            OutboxStatus.PENDING, NOW))
        .thenReturn(List.of(emails));
  }

  @Test
  void sendsDueEmailAndMarksItSent() {
    EmailOutbox email = pending("a@x.bg");
    givenDue(email);

    processor.processDue(NOW);

    verify(sender)
        .send(
            "WALK_BOOKED",
            "a@x.bg",
            Map.of("animalName", "Рекс", "startsAt", Instant.parse("2026-12-05T08:00:00Z")));
    assertEquals(OutboxStatus.SENT, email.getStatus());
    assertEquals(NOW, email.getSentAt());
    assertEquals(1, email.getAttempts());
  }

  @Test
  void failedSendStaysPendingAndIsRetriedLaterWithGrowingDelay() {
    EmailOutbox email = pending("a@x.bg");
    givenDue(email);
    doThrow(new RuntimeException("Brevo is down")).when(sender).send(any(), any(), any());

    processor.processDue(NOW);

    assertEquals(OutboxStatus.PENDING, email.getStatus());
    assertEquals(1, email.getAttempts());
    assertEquals(NOW.plusSeconds(30), email.getNextAttemptAt());
    assertEquals("Brevo is down", email.getLastError());

    processor.processDue(NOW);

    assertEquals(2, email.getAttempts());
    assertEquals(NOW.plusSeconds(60), email.getNextAttemptAt());
  }

  @Test
  void emailIsSentOnceTheEmailServiceComesBack() {
    EmailOutbox email = pending("a@x.bg");
    givenDue(email);
    doThrow(new RuntimeException("Brevo is down"))
        .doNothing()
        .when(sender)
        .send(any(), any(), any());

    processor.processDue(NOW);
    assertEquals(OutboxStatus.PENDING, email.getStatus());

    processor.processDue(NOW);
    assertEquals(OutboxStatus.SENT, email.getStatus());
    assertEquals(2, email.getAttempts());
    assertEquals(NOW, email.getSentAt());
  }

  @Test
  void givesUpAfterMaxAttempts() {
    EmailOutbox email = pending("a@x.bg");
    givenDue(email);
    doThrow(new RuntimeException("Brevo is down")).when(sender).send(any(), any(), any());

    for (int i = 0; i < OutboxProcessor.MAX_ATTEMPTS; i++) {
      processor.processDue(NOW);
    }

    assertEquals(OutboxStatus.FAILED, email.getStatus());
    assertEquals(OutboxProcessor.MAX_ATTEMPTS, email.getAttempts());
  }

  @Test
  void oneFailingEmailDoesNotBlockTheOthers() {
    EmailOutbox bad = pending("bad@x.bg");
    EmailOutbox good = pending("good@x.bg");
    givenDue(bad, good);
    doThrow(new RuntimeException("boom"))
        .when(sender)
        .send(eq("WALK_BOOKED"), eq("bad@x.bg"), any());

    processor.processDue(NOW);

    assertEquals(OutboxStatus.PENDING, bad.getStatus());
    assertEquals(OutboxStatus.SENT, good.getStatus());
  }

  @Test
  void restoresInstantsButKeepsOtherTextAsIs() {
    Map<String, Object> result =
        OutboxProcessor.toParameters(
            Map.of(
                "startsAt", "2026-12-05T08:00:00Z", "animalName", "Рекс", "applicationId", "12"));

    assertEquals(Instant.parse("2026-12-05T08:00:00Z"), result.get("startsAt"));
    assertEquals("Рекс", result.get("animalName"));
    assertEquals("12", result.get("applicationId"));
  }

  @Test
  void scheduledRunUsesTheClock() {
    EmailOutbox email = pending("a@x.bg");
    givenDue(email);

    processor.run();

    assertEquals(OutboxStatus.SENT, email.getStatus());
    assertEquals(NOW, email.getSentAt());
  }
}
