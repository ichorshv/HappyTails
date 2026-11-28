package com.happytails.adoption.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.happytails.adoption.entity.Application;
import com.happytails.adoption.enums.AnimalStatus;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.ApplicationRepository;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class StaffApplicationControllerTest {

  private static final String DECISION_URL = "/api/staff/applications/1/decision";

  private static final String APPROVE_REQUEST =
      """
      {
        "decision": "APPROVE"
      }
      """;

  private static final String REJECT_REQUEST =
      """
      {
        "decision": "REJECT",
        "reason": "Applicant does not meet requirements"
      }
      """;

  @Autowired private MockMvc mockMvc;

  @Autowired private ApplicationRepository applicationRepository;

  @Autowired private AnimalRepository animalRepository;

  // -------------------------
  // Security tests
  // -------------------------

  @Test
  void anonymousUserCannotDecideApplication() throws Exception {
    mockMvc
        .perform(
            post(DECISION_URL)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(APPROVE_REQUEST))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @WithMockUser(roles = "APPLICANT")
  void applicantCannotDecideApplication() throws Exception {
    mockMvc
        .perform(
            post(DECISION_URL)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(APPROVE_REQUEST))
        .andExpect(status().isForbidden());
  }

  @Test
  @WithMockUser(roles = "STAFF")
  void staffWithoutCsrfCannotDecideApplication() throws Exception {
    mockMvc
        .perform(
            post(DECISION_URL).contentType(MediaType.APPLICATION_JSON).content(APPROVE_REQUEST))
        .andExpect(status().isForbidden());
  }

  @Test
  @WithMockUser(roles = "STAFF")
  void staffCanAccessDecisionEndpoint() throws Exception {
    mockMvc
        .perform(
            post("/api/staff/applications/99999999/decision")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(APPROVE_REQUEST))
        .andExpect(status().isNotFound());
  }

  @Test
  @WithMockUser(roles = "ADMIN")
  void adminCanAccessDecisionEndpoint() throws Exception {
    mockMvc
        .perform(
            post("/api/staff/applications/99999999/decision")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(APPROVE_REQUEST))
        .andExpect(status().isNotFound());
  }

  // -------------------------
  // Approve application
  // -------------------------

  @Test
  @WithMockUser(roles = "STAFF")
  void approvingApplicationReservesAnimalInDatabase() throws Exception {

    Long animalId = 1L;

    assertEquals(
        AnimalStatus.AVAILABLE, animalRepository.findById(animalId).orElseThrow().getStatus());

    Application application = createApplication(animalId, ApplicationStatus.WALK_SCHEDULED);

    Long applicationId = application.getId();

    mockMvc
        .perform(
            post(decisionUrl(applicationId))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(APPROVE_REQUEST))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.applicationId").value(applicationId))
        .andExpect(jsonPath("$.status").value("APPROVED"))
        .andExpect(jsonPath("$.message").value("Application approved successfully."));

    Application updated = applicationRepository.findById(applicationId).orElseThrow();

    assertEquals(ApplicationStatus.APPROVED, updated.getStatus());

    assertEquals(
        AnimalStatus.RESERVED, animalRepository.findById(animalId).orElseThrow().getStatus());
  }

  // -------------------------
  // Reject application
  // -------------------------

  @Test
  @WithMockUser(roles = "STAFF")
  void rejectingApplicationSavesReasonInDatabase() throws Exception {

    Long animalId = 1L;

    Application application = createApplication(animalId, ApplicationStatus.WALK_SCHEDULED);

    Long applicationId = application.getId();

    mockMvc
        .perform(
            post(decisionUrl(applicationId))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(REJECT_REQUEST))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.applicationId").value(applicationId))
        .andExpect(jsonPath("$.status").value("REJECTED"))
        .andExpect(jsonPath("$.message").value("Application rejected successfully."));

    Application updated = applicationRepository.findById(applicationId).orElseThrow();

    assertEquals(ApplicationStatus.REJECTED, updated.getStatus());

    assertEquals("Applicant does not meet requirements", updated.getRejectionReason());

    assertEquals(
        AnimalStatus.AVAILABLE, animalRepository.findById(animalId).orElseThrow().getStatus());
  }

  // -------------------------
  // Complete adoption
  // -------------------------

  @Test
  @WithMockUser(roles = "STAFF")
  void completingApplicationMarksAnimalAdoptedInDatabase() throws Exception {

    Long animalId = 1L;

    Application application = createApplication(animalId, ApplicationStatus.WALK_SCHEDULED);

    Long applicationId = application.getId();

    mockMvc
        .perform(
            post(decisionUrl(applicationId))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(APPROVE_REQUEST))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("APPROVED"));

    assertEquals(
        AnimalStatus.RESERVED, animalRepository.findById(animalId).orElseThrow().getStatus());

    mockMvc
        .perform(post("/api/staff/applications/" + applicationId + "/complete").with(csrf()))
        .andExpect(status().isNoContent());

    Application updated = applicationRepository.findById(applicationId).orElseThrow();

    assertEquals(ApplicationStatus.COMPLETED, updated.getStatus());

    assertEquals(
        AnimalStatus.ADOPTED, animalRepository.findById(animalId).orElseThrow().getStatus());
  }

  // -------------------------
  // Invalid transitions
  // -------------------------

  @Test
  @WithMockUser(roles = "STAFF")
  void cannotApproveCompletedApplication() throws Exception {

    Long animalId = 1L;

    Application application = createApplication(animalId, ApplicationStatus.COMPLETED);

    Long applicationId = application.getId();

    mockMvc
        .perform(
            post(decisionUrl(applicationId))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(APPROVE_REQUEST))
        .andExpect(status().isConflict());

    Application updated = applicationRepository.findById(applicationId).orElseThrow();

    assertEquals(ApplicationStatus.COMPLETED, updated.getStatus());

    assertEquals(
        AnimalStatus.AVAILABLE, animalRepository.findById(animalId).orElseThrow().getStatus());
  }

  // -------------------------
  // Request validation
  // -------------------------

  @Test
  @WithMockUser(roles = "STAFF")
  void invalidDecisionReturnsBadRequest() throws Exception {
    mockMvc
        .perform(
            post(DECISION_URL)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "decision": "INVALID"
                    }
                    """))
        .andExpect(status().isBadRequest());
  }

  @Test
  @WithMockUser(roles = "STAFF")
  void rejectWithoutReasonReturnsBadRequest() throws Exception {
    mockMvc
        .perform(
            post(DECISION_URL)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "decision": "REJECT"
                    }
                    """))
        .andExpect(status().isBadRequest());
  }

  @Test
  @WithMockUser(roles = "STAFF")
  void missingDecisionReturnsBadRequest() throws Exception {
    mockMvc
        .perform(
            post(DECISION_URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isBadRequest());
  }

  // -------------------------
  // Transaction rollback
  // -------------------------

  @Test
  @WithMockUser(roles = "STAFF")
  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  void failedAnimalReservationRollsBackApplicationApproval() throws Exception {

    // Animal 7 is RESERVED in the existing seed data.
    Long animalId = 7L;

    assertEquals(
        AnimalStatus.RESERVED, animalRepository.findById(animalId).orElseThrow().getStatus());

    Application application = createApplication(animalId, ApplicationStatus.WALK_SCHEDULED);

    Long applicationId = application.getId();

    try {
      mockMvc
          .perform(
              post(decisionUrl(applicationId))
                  .with(csrf())
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(APPROVE_REQUEST))
          .andExpect(status().isConflict());

      Application updated = applicationRepository.findById(applicationId).orElseThrow();

      assertEquals(ApplicationStatus.WALK_SCHEDULED, updated.getStatus());

      assertEquals(
          AnimalStatus.RESERVED, animalRepository.findById(animalId).orElseThrow().getStatus());

    } finally {
      applicationRepository.deleteById(applicationId);
    }
  }

  // -------------------------
  // Helper methods
  // -------------------------

  private String decisionUrl(Long applicationId) {
    return "/api/staff/applications/" + applicationId + "/decision";
  }

  private Application createApplication(Long animalId, ApplicationStatus status) {

    Application application =
        new Application(
            10L, animalId, "Test Street", "Sofia", "Sofia", Instant.parse("2026-11-28T10:00:00Z"));

    application.setStatus(status);

    return applicationRepository.saveAndFlush(application);
  }
}
