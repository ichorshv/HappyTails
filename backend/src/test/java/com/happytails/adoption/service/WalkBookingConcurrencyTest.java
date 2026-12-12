package com.happytails.adoption.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

import com.happytails.adoption.dto.BookWalkRequest;
import com.happytails.adoption.entity.Application;
import com.happytails.adoption.entity.User;
import com.happytails.adoption.enums.Role;
import com.happytails.adoption.enums.WalkStatus;
import com.happytails.adoption.exception.ApiException;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.ApplicationRepository;
import com.happytails.adoption.repository.UserRepository;
import com.happytails.adoption.repository.WalkRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * Two applicants book the same hour for the same animal at the same moment. The test is not
 * transactional on purpose: each thread needs its own committed transaction. It cleans up only the
 * rows it created.
 */
@SpringBootTest
class WalkBookingConcurrencyTest {

  private static final ThreadLocal<Long> CURRENT_USER = new ThreadLocal<>();

  @Autowired private WalkBookingService bookingService;
  @Autowired private WalkSlotService walkSlotService;
  @Autowired private WalkRepository walkRepository;
  @Autowired private ApplicationRepository applicationRepository;
  @Autowired private AnimalRepository animalRepository;
  @Autowired private UserRepository userRepository;

  @MockitoBean private QueueService queueService;
  @MockitoBean private CurrentUserService currentUserService;
  @MockitoBean private WalkEmailListener walkEmailListener;

  private final List<Long> userIds = new ArrayList<>();
  private final List<Long> applicationIds = new ArrayList<>();

  private record Applicant(Long userId, Long applicationId) {}

  @BeforeEach
  void setUp() {
    when(queueService.isFirstInQueue(anyLong())).thenReturn(true);
    when(currentUserService.getCurrentUserId()).thenAnswer(invocation -> CURRENT_USER.get());
  }

  @AfterEach
  void cleanUp() {
    walkRepository.deleteAll(
        walkRepository.findAll().stream()
            .filter(walk -> applicationIds.contains(walk.getApplicationId()))
            .toList());
    applicationRepository.deleteAllById(applicationIds);
    userRepository.deleteAllById(userIds);
  }

  @Test
  @DisplayName("Two applicants booking the same hour at the same time: one wins, one gets 409")
  void twoApplicantsBookingTheSameSlotOnlyOneSucceeds() throws Exception {
    Long animalId = animalRepository.findAll().get(0).getId();
    var slots = walkSlotService.findFreeSlots(animalId).slots();
    assertFalse(slots.isEmpty(), "the test needs at least one free slot");
    Instant startsAt = slots.get(0).startsAt();

    Applicant first = createApplicant(animalId);
    Applicant second = createApplicant(animalId);

    ExecutorService pool = Executors.newFixedThreadPool(2);
    CountDownLatch ready = new CountDownLatch(2);
    CountDownLatch go = new CountDownLatch(1);
    Future<Throwable> firstResult = book(pool, first, startsAt, ready, go);
    Future<Throwable> secondResult = book(pool, second, startsAt, ready, go);

    ready.await(10, TimeUnit.SECONDS);
    go.countDown();
    Throwable firstError = firstResult.get(30, TimeUnit.SECONDS);
    Throwable secondError = secondResult.get(30, TimeUnit.SECONDS);
    pool.shutdown();

    List<Throwable> failures =
        java.util.stream.Stream.of(firstError, secondError).filter(Objects::nonNull).toList();
    assertEquals(1, failures.size(), "exactly one of the two bookings must fail");

    ApiException error = assertInstanceOf(ApiException.class, failures.get(0));
    assertEquals(HttpStatus.CONFLICT, error.getStatus());
    assertEquals("WALK_SLOT_TAKEN", error.getCode());

    long booked =
        walkRepository.findByStatusOrderByStartsAt(WalkStatus.BOOKED).stream()
            .filter(walk -> walk.getAnimalId().equals(animalId))
            .filter(walk -> walk.getStartsAt().equals(startsAt))
            .count();
    assertEquals(1, booked, "only one BOOKED walk may exist for the slot");
  }

  private Future<Throwable> book(
      ExecutorService pool,
      Applicant applicant,
      Instant startsAt,
      CountDownLatch ready,
      CountDownLatch go) {
    Callable<Throwable> task =
        () -> {
          CURRENT_USER.set(applicant.userId());
          try {
            ready.countDown();
            go.await();
            bookingService.book(new BookWalkRequest(applicant.applicationId(), startsAt));
            return null;
          } catch (Throwable e) {
            return e;
          } finally {
            CURRENT_USER.remove();
          }
        };
    return pool.submit(task);
  }

  private Applicant createApplicant(Long animalId) {
    User user =
        userRepository.save(
            new User(
                "concurrency-" + UUID.randomUUID() + "@example.com",
                "test-password-hash",
                "Concurrency Test",
                Role.APPLICANT,
                Instant.now()));
    userIds.add(user.getId());
    Application application =
        applicationRepository.save(
            new Application(user.getId(), animalId, "ул. Тест 1", "Sofia", "Sofia", Instant.now()));
    applicationIds.add(application.getId());
    return new Applicant(user.getId(), application.getId());
  }
}
