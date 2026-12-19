package com.happytails.adoption.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.Application;
import com.happytails.adoption.enums.AnimalSize;
import com.happytails.adoption.enums.AnimalStatus;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.enums.Species;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.ApplicationRepository;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser(roles = "STAFF")
class AdminAnimalUnpublishTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private AnimalRepository animalRepository;
  @Autowired private ApplicationRepository applicationRepository;

  private Long animal(AnimalStatus status) {
    Animal animal =
        new Animal(
            "Hide Test Dog",
            Species.DOG,
            24,
            AnimalSize.MEDIUM,
            "Animal for the hide test",
            true,
            true,
            null,
            Set.of(),
            Instant.now());
    animal.changeStatus(status);
    return animalRepository.saveAndFlush(animal).getId();
  }

  private void application(Long animalId, Long applicantId, ApplicationStatus status) {
    Application application =
        new Application(applicantId, animalId, "Test Street", "Sofia", "Sofia", Instant.now());
    application.setStatus(status);
    applicationRepository.saveAndFlush(application);
  }

  @Test
  void hidesAnAvailableAnimalFromTheCatalog() throws Exception {
    Long id = animal(AnimalStatus.AVAILABLE);

    mockMvc
        .perform(post("/api/admin/animals/" + id + "/unpublish").with(csrf()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("DRAFT"));

    mockMvc.perform(get("/api/animals/" + id)).andExpect(status().isNotFound());
  }

  @Test
  void finishedApplicationsDoNotBlockHiding() throws Exception {
    Long id = animal(AnimalStatus.AVAILABLE);
    application(id, 301L, ApplicationStatus.REJECTED);
    application(id, 302L, ApplicationStatus.WITHDRAWN);

    mockMvc
        .perform(post("/api/admin/animals/" + id + "/unpublish").with(csrf()))
        .andExpect(status().isOk());
  }

  @Test
  void applicationsInProgressBlockHiding() throws Exception {
    Long id = animal(AnimalStatus.AVAILABLE);
    application(id, 303L, ApplicationStatus.WAITING);

    mockMvc
        .perform(post("/api/admin/animals/" + id + "/unpublish").with(csrf()))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("ANIMAL_HAS_ACTIVE_APPLICATIONS"));

    mockMvc
        .perform(get("/api/animals/" + id))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("AVAILABLE"));
  }

  @Test
  void onlyAnAvailableAnimalCanBeHidden() throws Exception {
    for (AnimalStatus status :
        new AnimalStatus[] {AnimalStatus.DRAFT, AnimalStatus.RESERVED, AnimalStatus.ADOPTED}) {
      Long id = animal(status);
      mockMvc
          .perform(post("/api/admin/animals/" + id + "/unpublish").with(csrf()))
          .andExpect(status().isConflict())
          .andExpect(jsonPath("$.code").value("ANIMAL_NOT_AVAILABLE"));
    }
  }

  @Test
  void unknownAnimalReturns404() throws Exception {
    mockMvc
        .perform(post("/api/admin/animals/999999/unpublish").with(csrf()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("ANIMAL_NOT_FOUND"));
  }

  @Test
  @WithMockUser(roles = "APPLICANT")
  void applicantCannotHideAnimals() throws Exception {
    mockMvc
        .perform(post("/api/admin/animals/1/unpublish").with(csrf()))
        .andExpect(status().isForbidden());
  }
}
