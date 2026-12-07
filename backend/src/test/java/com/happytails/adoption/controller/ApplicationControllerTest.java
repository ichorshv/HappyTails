package com.happytails.adoption.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.happytails.adoption.entity.Application;
import com.happytails.adoption.entity.User;
import com.happytails.adoption.enums.AnimalStatus;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.enums.Role;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.ApplicationRepository;
import com.happytails.adoption.repository.UserRepository;
import com.happytails.adoption.service.AnimalStatusService;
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
class ApplicationControllerTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private ApplicationRepository applicationRepository;
  @Autowired private UserRepository userRepository;
  @Autowired private AnimalRepository animalRepository;
  @Autowired private AnimalStatusService animalStatusService;

  private User createUser(String email) {
    return userRepository.save(
        new User(
            email,
            "test-password-hash",
            "Test User",
            Role.APPLICANT,
            Instant.parse("2026-11-01T10:00:00Z")));
  }

  private Application createApplication(Long applicantId, ApplicationStatus status) {
    return createApplication(applicantId, 100L, status);
  }

  private Application createApplication(Long applicantId, Long animalId, ApplicationStatus status) {
    Application application =
        new Application(
            applicantId,
            animalId,
            "Test Street",
            "Sofia",
            "Sofia",
            Instant.parse("2026-11-01T10:00:00Z"));

    application.setStatus(status);
    return applicationRepository.saveAndFlush(application);
  }

  @Test
  @WithMockUser(username = "my-applications@example.com", roles = "APPLICANT")
  void myApplicationsReturnsOnlyCurrentUsersApplications() throws Exception {
    User owner = createUser("my-applications@example.com");
    User other = createUser("other-applicant@example.com");

    Application ownApplication = createApplication(owner.getId(), 100L, ApplicationStatus.WAITING);

    createApplication(other.getId(), 101L, ApplicationStatus.WAITING);

    mockMvc
        .perform(get("/api/applications/my"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].id").value(ownApplication.getId()))
        .andExpect(jsonPath("$[0].animalId").value(100))
        .andExpect(jsonPath("$[0].status").value("WAITING"))
        .andExpect(jsonPath("$[0].queuePosition").value(1));
  }

  @Test
  @WithMockUser(username = "ordered-applications@example.com", roles = "APPLICANT")
  void myApplicationsReturnsNewestFirst() throws Exception {
    User owner = createUser("ordered-applications@example.com");

    Application first = createApplication(owner.getId(), 100L, ApplicationStatus.WAITING);

    Application second = createApplication(owner.getId(), 101L, ApplicationStatus.WAITING);

    mockMvc
        .perform(get("/api/applications/my"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2))
        .andExpect(jsonPath("$[0].id").value(second.getId()))
        .andExpect(jsonPath("$[1].id").value(first.getId()))
        .andExpect(jsonPath("$[0].submittedAt").exists())
        .andExpect(jsonPath("$[1].submittedAt").exists());
  }

  // ---------------------------------
  // GET /api/applications/{id}/status
  // ---------------------------------

  @Test
  void anonymousUserCannotViewApplicationStatus() throws Exception {
    mockMvc
        .perform(get("/api/applications/1/status"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
  }

  @Test
  @WithMockUser(username = "owner@example.com", roles = "APPLICANT")
  void ownerCanViewApplicationStatus() throws Exception {
    User owner = createUser("owner@example.com");
    Application application = createApplication(owner.getId(), ApplicationStatus.WAITING);

    mockMvc
        .perform(get("/api/applications/" + application.getId() + "/status"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.applicationId").value(application.getId()))
        .andExpect(jsonPath("$.status").value("WAITING"))
        .andExpect(jsonPath("$.queuePosition").value(1))
        .andExpect(jsonPath("$.deadline").isEmpty());
  }

  @Test
  @WithMockUser(username = "viewer@example.com", roles = "APPLICANT")
  void applicantCannotViewSomeoneElsesApplication() throws Exception {
    createUser("viewer@example.com");
    User owner = createUser("owner@example.com");

    Application application = createApplication(owner.getId(), ApplicationStatus.WAITING);

    mockMvc
        .perform(get("/api/applications/" + application.getId() + "/status"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("APPLICATION_ACCESS_DENIED"));
  }

  @Test
  @WithMockUser(username = "owner@example.com", roles = "APPLICANT")
  void missingApplicationReturns404() throws Exception {
    createUser("owner@example.com");

    mockMvc
        .perform(get("/api/applications/999999999/status"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("APPLICATION_NOT_FOUND"));
  }

  // -------------------------------------
  // POST /api/applications/{id}/withdraw
  // -------------------------------------

  @Test
  void anonymousUserCannotWithdrawApplication() throws Exception {
    mockMvc
        .perform(post("/api/applications/1/withdraw").with(csrf()))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @WithMockUser(username = "owner@example.com", roles = "APPLICANT")
  void ownerCanWithdrawWaitingApplication() throws Exception {
    User owner = createUser("owner@example.com");

    Application application = createApplication(owner.getId(), 1L, ApplicationStatus.WAITING);

    Long applicationId = application.getId();

    mockMvc
        .perform(post("/api/applications/" + applicationId + "/withdraw").with(csrf()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.applicationId").value(applicationId))
        .andExpect(jsonPath("$.status").value("WITHDRAWN"))
        .andExpect(jsonPath("$.message").value("Application withdrawn successfully."));

    Application updated = applicationRepository.findById(applicationId).orElseThrow();

    assertEquals(ApplicationStatus.WITHDRAWN, updated.getStatus());

    assertEquals(AnimalStatus.AVAILABLE, animalRepository.findById(1L).orElseThrow().getStatus());
  }

  @Test
  @WithMockUser(username = "owner@example.com", roles = "APPLICANT")
  void ownerCanWithdrawApprovedApplicationAndReleaseAnimal() throws Exception {
    User owner = createUser("owner@example.com");

    Long animalId = 1L;

    Application application =
        createApplication(owner.getId(), animalId, ApplicationStatus.APPROVED);

    animalStatusService.markReserved(animalId);

    assertEquals(
        AnimalStatus.RESERVED, animalRepository.findById(animalId).orElseThrow().getStatus());

    Long applicationId = application.getId();

    mockMvc
        .perform(post("/api/applications/" + applicationId + "/withdraw").with(csrf()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("WITHDRAWN"));

    assertEquals(
        ApplicationStatus.WITHDRAWN,
        applicationRepository.findById(applicationId).orElseThrow().getStatus());

    assertEquals(
        AnimalStatus.AVAILABLE, animalRepository.findById(animalId).orElseThrow().getStatus());
  }

  @Test
  @WithMockUser(username = "viewer@example.com", roles = "APPLICANT")
  void applicantCannotWithdrawSomeoneElsesApplication() throws Exception {
    createUser("viewer@example.com");
    User owner = createUser("owner@example.com");

    Application application = createApplication(owner.getId(), 1L, ApplicationStatus.WAITING);

    Long applicationId = application.getId();

    mockMvc
        .perform(post("/api/applications/" + applicationId + "/withdraw").with(csrf()))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("APPLICATION_ACCESS_DENIED"));

    assertEquals(
        ApplicationStatus.WAITING,
        applicationRepository.findById(applicationId).orElseThrow().getStatus());
  }

  @Test
  @WithMockUser(username = "owner@example.com", roles = "APPLICANT")
  void missingWithdrawalApplicationReturns404() throws Exception {
    createUser("owner@example.com");

    mockMvc
        .perform(post("/api/applications/999999999/withdraw").with(csrf()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("APPLICATION_NOT_FOUND"));
  }

  @Test
  @WithMockUser(username = "owner@example.com", roles = "APPLICANT")
  void cannotWithdrawCompletedApplication() throws Exception {
    User owner = createUser("owner@example.com");

    Application application = createApplication(owner.getId(), 1L, ApplicationStatus.COMPLETED);

    Long applicationId = application.getId();

    mockMvc
        .perform(post("/api/applications/" + applicationId + "/withdraw").with(csrf()))
        .andExpect(status().isConflict());

    assertEquals(
        ApplicationStatus.COMPLETED,
        applicationRepository.findById(applicationId).orElseThrow().getStatus());
  }
}
