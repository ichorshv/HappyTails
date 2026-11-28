package com.happytails.adoption.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.happytails.adoption.entity.Application;
import com.happytails.adoption.entity.User;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.enums.Role;
import com.happytails.adoption.repository.ApplicationRepository;
import com.happytails.adoption.repository.UserRepository;
import java.time.Instant;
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
class StaffApplicationQueryControllerTest {

  private static final String ANIMALS_URL = "/api/staff/applications/animals";
  private static final String QUEUE_URL = "/api/staff/applications";

  // Seed data (animals_seed_data migration): 1 is Мира, 2 is Скуби
  private static final long MIRA = 1L;
  private static final long SCOOBY = 2L;

  @Autowired private MockMvc mockMvc;
  @Autowired private ApplicationRepository applicationRepository;
  @Autowired private UserRepository userRepository;

  @Test
  void anonymousUserCannotSeeQueues() throws Exception {
    mockMvc.perform(get(ANIMALS_URL)).andExpect(status().isUnauthorized());
    mockMvc.perform(get(QUEUE_URL).param("animalId", "1")).andExpect(status().isUnauthorized());
  }

  @Test
  @WithMockUser(roles = "APPLICANT")
  void applicantCannotSeeQueues() throws Exception {
    mockMvc.perform(get(ANIMALS_URL)).andExpect(status().isForbidden());
    mockMvc.perform(get(QUEUE_URL).param("animalId", "1")).andExpect(status().isForbidden());
  }

  @Test
  @WithMockUser(roles = "STAFF")
  void listsOnlyAnimalsWithApplicationsInProgress() throws Exception {
    User ana = applicant("ana@test.bg", "Ана Петрова");
    User boris = applicant("boris@test.bg", "Борис Иванов");
    application(ana, MIRA, ApplicationStatus.YOUR_TURN, "2026-11-20T10:00:00Z");
    application(boris, MIRA, ApplicationStatus.WAITING, "2026-11-21T10:00:00Z");
    // Only finished applications: Скуби is not in the list
    application(ana, SCOOBY, ApplicationStatus.REJECTED, "2026-11-19T10:00:00Z");

    mockMvc
        .perform(get(ANIMALS_URL))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].animalId").value(MIRA))
        .andExpect(jsonPath("$[0].name").value("Мира"))
        .andExpect(jsonPath("$[0].species").value("DOG"))
        .andExpect(jsonPath("$[0].activeApplications").value(2));
  }

  @Test
  @WithMockUser(roles = "ADMIN")
  void adminCanSeeQueuesToo() throws Exception {
    mockMvc.perform(get(ANIMALS_URL)).andExpect(status().isOk());
  }

  @Test
  @WithMockUser(roles = "STAFF")
  void queueIsInSubmitOrderWithPlacesApplicantsAndActions() throws Exception {
    User ana = applicant("ana@test.bg", "Ана Петрова");
    User boris = applicant("boris@test.bg", "Борис Иванов");
    User vera = applicant("vera@test.bg", "Вера Колева");
    application(vera, MIRA, ApplicationStatus.WITHDRAWN, "2026-11-18T10:00:00Z");
    application(ana, MIRA, ApplicationStatus.WALK_SCHEDULED, "2026-11-20T10:00:00Z");
    application(boris, MIRA, ApplicationStatus.WAITING, "2026-11-21T10:00:00Z");

    mockMvc
        .perform(get(QUEUE_URL).param("animalId", String.valueOf(MIRA)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(3)))
        // Finished: no place in the queue and nothing to do
        .andExpect(jsonPath("$[0].applicantName").value("Вера Колева"))
        .andExpect(jsonPath("$[0].status").value("WITHDRAWN"))
        .andExpect(jsonPath("$[0].position").value(nullValue()))
        .andExpect(jsonPath("$[0].actions", empty()))
        // After a walk: can be approved or rejected
        .andExpect(jsonPath("$[1].applicantName").value("Ана Петрова"))
        .andExpect(jsonPath("$[1].applicantEmail").value("ana@test.bg"))
        .andExpect(jsonPath("$[1].position").value(1))
        .andExpect(jsonPath("$[1].actions", contains("APPROVE", "REJECT")))
        // Still waiting: only rejected
        .andExpect(jsonPath("$[2].applicantName").value("Борис Иванов"))
        .andExpect(jsonPath("$[2].position").value(2))
        .andExpect(jsonPath("$[2].actions", contains("REJECT")));
  }

  @Test
  @WithMockUser(roles = "STAFF")
  void approvedApplicationCanOnlyBeCompleted() throws Exception {
    application(applicant("ana@test.bg", "Ана Петрова"), MIRA, ApplicationStatus.APPROVED, null);

    mockMvc
        .perform(get(QUEUE_URL).param("animalId", String.valueOf(MIRA)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].actions", contains("COMPLETE")));
  }

  @Test
  @WithMockUser(roles = "STAFF")
  void animalWithoutApplicationsHasEmptyQueue() throws Exception {
    mockMvc
        .perform(get(QUEUE_URL).param("animalId", String.valueOf(SCOOBY)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", empty()));
  }

  @Test
  @WithMockUser(roles = "STAFF")
  void unknownAnimalReturnsNotFound() throws Exception {
    mockMvc
        .perform(get(QUEUE_URL).param("animalId", "999999"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("ANIMAL_NOT_FOUND"));
  }

  private User applicant(String email, String fullName) {
    return userRepository.saveAndFlush(
        new User(email, "hash", fullName, Role.APPLICANT, Instant.parse("2026-11-01T10:00:00Z")));
  }

  private void application(User applicant, long animalId, ApplicationStatus status, String at) {
    Application application =
        new Application(
            applicant.getId(),
            animalId,
            "ул. Тестова 1",
            "София",
            "Столична",
            Instant.parse(at == null ? "2026-11-22T10:00:00Z" : at));
    application.setStatus(status);
    applicationRepository.saveAndFlush(application);
  }
}
