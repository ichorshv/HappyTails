package com.happytails.adoption.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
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
import org.junit.jupiter.api.DisplayName;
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
class AdminAdoptedMapControllerTest {

  private static final String URL = "/api/admin/adopted-map";

  // Seed data (animals_seed_data migration): 1 is Мира, 2 is Скуби.
  // The demo data has a completed application only for Пухчо, so these two are free in any case.
  private static final long MIRA = 1L;
  private static final long SCOOBY = 2L;

  @Autowired private MockMvc mockMvc;
  @Autowired private ApplicationRepository applicationRepository;
  @Autowired private UserRepository userRepository;

  @Test
  @DisplayName("Anonymous user gets 401")
  void anonymousUserCannotSeeTheMap() throws Exception {
    mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());
  }

  @Test
  @WithMockUser(roles = "APPLICANT")
  @DisplayName("Applicant gets 403")
  void applicantCannotSeeTheMap() throws Exception {
    mockMvc.perform(get(URL)).andExpect(status().isForbidden());
  }

  @Test
  @WithMockUser(roles = "STAFF")
  @DisplayName("Staff sees the adopted animal with coordinates rounded to 2 decimal places")
  void staffSeesRoundedCoordinates() throws Exception {
    adoptedAt(MIRA, ApplicationStatus.COMPLETED, 42.696789, 23.321943);

    mockMvc
        .perform(get(URL))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[?(@.animalId == 1)].animalName", contains("Мира")))
        .andExpect(jsonPath("$[?(@.animalId == 1)].lat", contains(42.7)))
        .andExpect(jsonPath("$[?(@.animalId == 1)].lon", contains(23.32)))
        // The exact address is not part of the answer
        .andExpect(jsonPath("$[?(@.animalId == 1)].street", empty()))
        .andExpect(jsonPath("$[?(@.animalId == 1)].city", empty()));
  }

  @Test
  @WithMockUser(roles = "ADMIN")
  @DisplayName("Admin can see the map too")
  void adminCanSeeTheMap() throws Exception {
    mockMvc.perform(get(URL)).andExpect(status().isOk());
  }

  @Test
  @WithMockUser(roles = "STAFF")
  @DisplayName("Only completed applications are on the map")
  void applicationsInProgressAreNotShown() throws Exception {
    adoptedAt(SCOOBY, ApplicationStatus.APPROVED, 42.70, 23.32);

    mockMvc
        .perform(get(URL))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[?(@.animalId == 2)]", empty()));
  }

  @Test
  @WithMockUser(roles = "STAFF")
  @DisplayName("A completed application without coordinates is left out")
  void applicationWithoutCoordinatesIsSkipped() throws Exception {
    application(MIRA, ApplicationStatus.COMPLETED);

    mockMvc
        .perform(get(URL))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[?(@.animalId == 1)]", empty()));
  }

  private void adoptedAt(long animalId, ApplicationStatus status, double lat, double lon) {
    Application application = application(animalId, status);
    application.setLocation(lat, lon, 5.0);
    applicationRepository.saveAndFlush(application);
  }

  private Application application(long animalId, ApplicationStatus status) {
    User applicant =
        userRepository.saveAndFlush(
            new User(
                ("map" + animalId + status + "@test.bg").toLowerCase(),
                "hash",
                "Тест Кандидат",
                Role.APPLICANT,
                Instant.parse("2026-11-01T10:00:00Z")));
    Application application =
        new Application(
            applicant.getId(),
            animalId,
            "ул. Тестова 1",
            "София",
            "Столична",
            Instant.parse("2026-11-20T10:00:00Z"));
    application.setStatus(status);
    return applicationRepository.saveAndFlush(application);
  }
}
