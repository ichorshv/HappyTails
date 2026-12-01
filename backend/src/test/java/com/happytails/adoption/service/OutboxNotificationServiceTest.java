package com.happytails.adoption.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.happytails.adoption.entity.EmailOutbox;
import com.happytails.adoption.enums.OutboxStatus;
import com.happytails.adoption.repository.EmailOutboxRepository;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class OutboxNotificationServiceTest {

  private final EmailOutboxRepository repository = mock(EmailOutboxRepository.class);
  private final OutboxNotificationService service = new OutboxNotificationService(repository);

  @Test
  void savesEmailInOutboxWithParametersAsText() {
    Map<String, Object> parameters = new HashMap<>();
    parameters.put("applicationId", 12L);
    parameters.put("startsAt", Instant.parse("2026-12-05T08:00:00Z"));
    parameters.put("reason", null);

    service.send("WALK_BOOKED", "a@x.bg", parameters);

    ArgumentCaptor<EmailOutbox> captor = ArgumentCaptor.forClass(EmailOutbox.class);
    verify(repository).save(captor.capture());
    EmailOutbox saved = captor.getValue();
    assertEquals("WALK_BOOKED", saved.getTemplate());
    assertEquals("a@x.bg", saved.getRecipient());
    assertEquals(OutboxStatus.PENDING, saved.getStatus());
    assertEquals(
        Map.of("applicationId", "12", "startsAt", "2026-12-05T08:00:00Z"), saved.getParameters());
  }

  @Test
  void acceptsMissingParameters() {
    service.send("WALK_CANCELLED", "a@x.bg", null);

    ArgumentCaptor<EmailOutbox> captor = ArgumentCaptor.forClass(EmailOutbox.class);
    verify(repository).save(captor.capture());
    assertEquals(Map.of(), captor.getValue().getParameters());
  }
}
