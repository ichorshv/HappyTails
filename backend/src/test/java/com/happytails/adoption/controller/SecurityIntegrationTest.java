package com.happytails.adoption.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.Application;
import com.happytails.adoption.entity.User;
import com.happytails.adoption.entity.Walk;
import com.happytails.adoption.enums.AnimalSize;
import com.happytails.adoption.enums.Role;
import com.happytails.adoption.enums.Species;
import com.happytails.adoption.enums.WalkStatus;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.ApplicationRepository;
import com.happytails.adoption.repository.UserRepository;
import com.happytails.adoption.repository.WalkRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Access rules with real users: the accounts are in PostgreSQL, log in through /api/auth/login and
 * use the session they get back. No @WithMockUser here, so the whole chain is tested: password
 * check, session, role from the database and the rules in SecurityConfig.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SecurityIntegrationTest {

  private static final String PASSWORD = "Parola123";
  private static final Instant CREATED = Instant.parse("2026-12-01T10:00:00Z");

  @Autowired private MockMvc mockMvc;
  @Autowired private UserRepository userRepository;
  @Autowired private AnimalRepository animalRepository;
  @Autowired private ApplicationRepository applicationRepository;
  @Autowired private WalkRepository walkRepository;
  @Autowired private PasswordEncoder passwordEncoder;

  @BeforeEach
  void createAccounts() {
    saveUser("applicant@example.com", Role.APPLICANT);
    saveUser("other@example.com", Role.APPLICANT);
    saveUser("staff@example.com", Role.STAFF);
    saveUser("admin@example.com", Role.ADMIN);
  }

  @ParameterizedTest(name = "{0} → {1} → {2}")
  @CsvSource({
    // public
    "anonymous, /api/animals, 200",
    "applicant, /api/animals, 200",
    "staff,     /api/animals, 200",
    "admin,     /api/animals, 200",
    // any logged-in user
    "anonymous, /api/auth/me, 401",
    "applicant, /api/auth/me, 200",
    "staff,     /api/auth/me, 200",
    "admin,     /api/auth/me, 200",
    // applicant only
    "anonymous, /api/walks/my, 401",
    "applicant, /api/walks/my, 200",
    "staff,     /api/walks/my, 403",
    "admin,     /api/walks/my, 403",
    // staff and admin
    "anonymous, /api/staff/applications/animals, 401",
    "applicant, /api/staff/applications/animals, 403",
    "staff,     /api/staff/applications/animals, 200",
    "admin,     /api/staff/applications/animals, 200",
    // admin only
    "anonymous, /api/admin/users, 401",
    "applicant, /api/admin/users, 403",
    "staff,     /api/admin/users, 403",
    "admin,     /api/admin/users, 200",
    // not in docs/api: closed for everyone
    "anonymous, /api/something-else, 401",
    "applicant, /api/something-else, 403",
    "staff,     /api/something-else, 403",
    "admin,     /api/something-else, 403",
  })
  @DisplayName("Each role gets the right answer on each access level")
  void roleMatrix(String who, String url, int expected) throws Exception {
    var request = get(url);
    if (!who.equals("anonymous")) {
      request.session(login(who + "@example.com"));
    }
    mockMvc.perform(request).andExpect(status().is(expected));
  }

  @Test
  @DisplayName("An applicant cannot read the status of another applicant's application")
  void otherApplicantCannotReadApplicationStatus() throws Exception {
    Application application = saveApplicationOf("applicant@example.com");
    String url = "/api/applications/" + application.getId() + "/status";

    mockMvc
        .perform(get(url).session(login("other@example.com")))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("APPLICATION_ACCESS_DENIED"));
    mockMvc.perform(get(url).session(login("applicant@example.com"))).andExpect(status().isOk());
    mockMvc.perform(get(url).session(login("staff@example.com"))).andExpect(status().isOk());
  }

  @Test
  @DisplayName("An applicant cannot cancel another applicant's walk")
  void otherApplicantCannotCancelWalk() throws Exception {
    Application application = saveApplicationOf("applicant@example.com");
    Instant start = Instant.now().plus(Duration.ofDays(2));
    Walk walk =
        walkRepository.saveAndFlush(
            new Walk(
                application.getId(),
                application.getAnimalId(),
                application.getApplicantId(),
                start,
                start.plus(Duration.ofHours(1)),
                CREATED));

    mockMvc
        .perform(
            delete("/api/walks/" + walk.getId()).with(csrf()).session(login("other@example.com")))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));

    assertEquals(
        WalkStatus.BOOKED, walkRepository.findById(walk.getId()).orElseThrow().getStatus());
  }

  private void saveUser(String email, Role role) {
    userRepository.save(new User(email, passwordEncoder.encode(PASSWORD), email, role, CREATED));
  }

  private Application saveApplicationOf(String email) {
    User applicant = userRepository.findByEmail(email).orElseThrow();
    Animal animal =
        animalRepository.save(
            new Animal(
                "Рекс",
                Species.DOG,
                24,
                AnimalSize.MEDIUM,
                "Тестово куче.",
                true,
                true,
                null,
                Set.of(),
                CREATED));
    return applicationRepository.saveAndFlush(
        new Application(
            applicant.getId(), animal.getId(), "ул. Витоша 1", "София", "Столична", CREATED));
  }

  private MockHttpSession login(String email) throws Exception {
    return (MockHttpSession)
        mockMvc
            .perform(
                post("/api/auth/login")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"email\": \"%s\", \"password\": \"%s\"}".formatted(email, PASSWORD)))
            .andExpect(status().isOk())
            .andReturn()
            .getRequest()
            .getSession(false);
  }
}
