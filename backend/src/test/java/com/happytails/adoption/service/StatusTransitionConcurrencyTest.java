package com.happytails.adoption.service;

import static org.junit.jupiter.api.Assertions.*;

import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.Application;
import com.happytails.adoption.enums.AnimalSize;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.enums.Species;
import com.happytails.adoption.exception.ApiException;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.ApplicationRepository;
import java.time.Instant;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;

@SpringBootTest
class StatusTransitionConcurrencyTest {

  @Autowired private AnimalRepository animalRepository;
  @Autowired private ApplicationRepository applicationRepository;
  @Autowired private StatusTransitionService statusTransitionService;

  @Test
  void concurrentChangesOfSameApplicationAllowOnlyOneTransition() throws Exception {

    Long animalId = null;
    Long firstId = null;
    Long secondId = null;
    Long thirdId = null;

    ExecutorService executor = Executors.newFixedThreadPool(2);

    try {
      Animal animal =
          new Animal(
              "Status Concurrency Test Dog",
              Species.DOG,
              24,
              AnimalSize.MEDIUM,
              "Animal for concurrent status changes",
              true,
              true,
              null,
              Set.of(),
              Instant.now());

      animalId = animalRepository.saveAndFlush(animal).getId();

      Instant submittedAt = Instant.parse("2026-11-01T10:00:00Z");

      Application first =
          new Application(901L, animalId, "Street 1", "Sofia", "Sofia", submittedAt);

      first.setStatus(ApplicationStatus.YOUR_TURN);
      first.setTurnDeadline(Instant.now().plusSeconds(3600));

      firstId = applicationRepository.saveAndFlush(first).getId();

      Application second =
          new Application(
              902L, animalId, "Street 2", "Sofia", "Sofia", submittedAt.plusSeconds(60));

      second.setStatus(ApplicationStatus.WAITING);
      secondId = applicationRepository.saveAndFlush(second).getId();
      Application third =
          new Application(
              903L, animalId, "Street 3", "Sofia", "Sofia", submittedAt.plusSeconds(120));

      third.setStatus(ApplicationStatus.WAITING);
      thirdId = applicationRepository.saveAndFlush(third).getId();

      Long candidateId = firstId;
      CountDownLatch start = new CountDownLatch(1);

      Future<Boolean> withdrawTask =
          executor.submit(
              () -> {
                start.await();

                try {
                  statusTransitionService.changeStatus(candidateId, ApplicationStatus.WITHDRAWN);
                  return true;
                } catch (ApiException exception) {
                  assertEquals(HttpStatus.CONFLICT, exception.getStatus());
                  return false;
                }
              });

      Future<Boolean> rejectTask =
          executor.submit(
              () -> {
                start.await();

                try {
                  statusTransitionService.changeStatus(candidateId, ApplicationStatus.REJECTED);
                  return true;
                } catch (ApiException exception) {
                  assertEquals(HttpStatus.CONFLICT, exception.getStatus());
                  return false;
                }
              });

      start.countDown();

      boolean withdrawn = withdrawTask.get(20, TimeUnit.SECONDS);
      boolean rejected = rejectTask.get(20, TimeUnit.SECONDS);

      // Exactly one operation must succeed.
      assertNotEquals(withdrawn, rejected);

      Application updatedFirst = applicationRepository.findById(firstId).orElseThrow();

      Application updatedSecond = applicationRepository.findById(secondId).orElseThrow();

      assertEquals(
          withdrawn ? ApplicationStatus.WITHDRAWN : ApplicationStatus.REJECTED,
          updatedFirst.getStatus());

      assertEquals(ApplicationStatus.YOUR_TURN, updatedSecond.getStatus());

      assertNotNull(updatedSecond.getTurnDeadline());
      Application updatedThird = applicationRepository.findById(thirdId).orElseThrow();

      assertEquals(ApplicationStatus.WAITING, updatedThird.getStatus());
      assertNull(updatedThird.getTurnDeadline());

    } finally {
      executor.shutdownNow();

      if (thirdId != null) {
        applicationRepository.deleteById(thirdId);
      }

      if (secondId != null) {
        applicationRepository.deleteById(secondId);
      }

      if (firstId != null) {
        applicationRepository.deleteById(firstId);
      }

      if (animalId != null) {
        animalRepository.deleteById(animalId);
      }
    }
  }
}
