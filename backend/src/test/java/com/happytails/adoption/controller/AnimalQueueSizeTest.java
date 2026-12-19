package com.happytails.adoption.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.Application;
import com.happytails.adoption.enums.AnimalSize;
import com.happytails.adoption.enums.AnimalStatus;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.enums.Sex;
import com.happytails.adoption.enums.Species;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.ApplicationRepository;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AnimalQueueSizeTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private AnimalRepository animalRepository;
  @Autowired private ApplicationRepository applicationRepository;

  private Long publicAnimal(Sex sex) {
    Animal animal =
        new Animal(
            "Queue Size Dog",
            Species.DOG,
            24,
            AnimalSize.MEDIUM,
            "Animal for the queue size test",
            true,
            true,
            null,
            Set.of(),
            Instant.now());
    animal.setSex(sex);
    animal.changeStatus(AnimalStatus.AVAILABLE);
    return animalRepository.saveAndFlush(animal).getId();
  }

  private void application(Long animalId, Long applicantId, ApplicationStatus status) {
    Application application =
        new Application(applicantId, animalId, "Test Street", "Sofia", "Sofia", Instant.now());
    application.setStatus(status);
    applicationRepository.saveAndFlush(application);
  }

  @Test
  void countsOnlyApplicationsThatHoldAPlaceInTheQueue() throws Exception {
    Long animalId = publicAnimal(Sex.FEMALE);
    application(animalId, 201L, ApplicationStatus.WAITING);
    application(animalId, 202L, ApplicationStatus.YOUR_TURN);
    application(animalId, 203L, ApplicationStatus.WALK_SCHEDULED);
    application(animalId, 204L, ApplicationStatus.REJECTED);
    application(animalId, 205L, ApplicationStatus.WITHDRAWN);

    mockMvc
        .perform(get("/api/animals/" + animalId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.queueSize").value(3));
  }

  @Test
  void queueSizeIsZeroWithoutApplications() throws Exception {
    Long animalId = publicAnimal(Sex.MALE);

    mockMvc
        .perform(get("/api/animals/" + animalId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.queueSize").value(0));
  }

  @Test
  void showsTheSexInDetailsAndInTheCatalog() throws Exception {
    Long animalId = publicAnimal(Sex.FEMALE);

    mockMvc
        .perform(get("/api/animals/" + animalId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.sex").value("FEMALE"));
    mockMvc
        .perform(get("/api/animals"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[?(@.id == " + animalId + ")].sex").value("FEMALE"));
  }
}
