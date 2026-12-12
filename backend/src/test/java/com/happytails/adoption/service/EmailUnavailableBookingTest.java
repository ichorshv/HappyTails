package com.happytails.adoption.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.happytails.adoption.dto.BookWalkRequest;
import com.happytails.adoption.entity.Application;
import com.happytails.adoption.entity.EmailOutbox;
import com.happytails.adoption.entity.User;
import com.happytails.adoption.enums.OutboxStatus;
import com.happytails.adoption.enums.Role;
import com.happytails.adoption.enums.WalkStatus;
import com.happytails.adoption.exception.NotificationDeliveryException;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.ApplicationRepository;
import com.happytails.adoption.repository.EmailOutboxRepository;
import com.happytails.adoption.repository.UserRepository;
import com.happytails.adoption.repository.WalkRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * The email service is down, but booking a walk still works and the email waits in the outbox. The
 * test is not transactional: the booking and the outbox row must really be committed. It cleans up
 * only the rows it created.
 */
@SpringBootTest
class EmailUnavailableBookingTest {

  @Autowired private WalkBookingService bookingService;
  @Autowired private WalkSlotService walkSlotService;
  @Autowired private WalkRepository walkRepository;
  @Autowired private ApplicationRepository applicationRepository;
  @Autowired private AnimalRepository animalRepository;
  @Autowired private UserRepository userRepository;
  @Autowired private EmailOutboxRepository emailOutboxRepository;

  @MockitoBean private QueueService queueService;
  @MockitoBean private CurrentUserService currentUserService;
  @MockitoBean private EmailSender emailSender;
  // The real processor runs on a timer; it must not touch the shared database in this test.
  @MockitoBean private OutboxProcessor outboxProcessor;

  private Long userId;
  private Long applicationId;
  private String email;

  @BeforeEach
  void setUp() {
    email = "outbox-" + UUID.randomUUID() + "@example.com";
    User user =
        userRepository.save(
            new User(email, "test-password-hash", "Outbox Test", Role.APPLICANT, Instant.now()));
    userId = user.getId();
    Long animalId = animalRepository.findAll().get(0).getId();
    applicationId =
        applicationRepository
            .save(new Application(userId, animalId, "ул. Тест 1", "Sofia", "Sofia", Instant.now()))
            .getId();

    when(queueService.isFirstInQueue(any())).thenReturn(true);
    when(currentUserService.getCurrentUserId()).thenReturn(userId);
    doThrow(new NotificationDeliveryException("SMTP is down", new RuntimeException("refused")))
        .when(emailSender)
        .send(any(), any(), any());
  }

  @AfterEach
  void cleanUp() {
    emailOutboxRepository.deleteAll(
        emailOutboxRepository.findAll().stream()
            .filter(row -> email.equals(row.getRecipient()))
            .toList());
    walkRepository.deleteAll(
        walkRepository.findAll().stream()
            .filter(walk -> applicationId.equals(walk.getApplicationId()))
            .toList());
    applicationRepository.deleteById(applicationId);
    userRepository.deleteById(userId);
  }

  @Test
  @DisplayName(
      "With the email service down the walk is still booked and the email waits in the outbox")
  void bookingSucceedsAndEmailWaitsInOutbox() throws Exception {
    Long animalId = applicationRepository.findById(applicationId).orElseThrow().getAnimalId();
    var slots = walkSlotService.findFreeSlots(animalId).slots();
    assertFalse(slots.isEmpty(), "the test needs at least one free slot");

    bookingService.book(new BookWalkRequest(applicationId, slots.get(0).startsAt()));

    assertTrue(
        walkRepository.findByApplicationIdAndStatus(applicationId, WalkStatus.BOOKED).isPresent(),
        "the booking must be saved even though email is down");

    EmailOutbox waiting = awaitOutboxRow();
    assertEquals(OutboxStatus.PENDING, waiting.getStatus());
    assertEquals(0, waiting.getAttempts());
    verify(emailSender, never()).send(any(), any(), any());
  }

  private EmailOutbox awaitOutboxRow() throws InterruptedException {
    for (int i = 0; i < 50; i++) {
      List<EmailOutbox> rows =
          emailOutboxRepository.findAll().stream()
              .filter(row -> email.equals(row.getRecipient()))
              .toList();
      if (!rows.isEmpty()) {
        return rows.get(0);
      }
      Thread.sleep(100);
    }
    throw new AssertionError("no email was written to the outbox for " + email);
  }
}
