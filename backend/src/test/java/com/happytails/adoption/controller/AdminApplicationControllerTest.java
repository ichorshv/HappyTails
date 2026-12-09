package com.happytails.adoption.controller;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.happytails.adoption.entity.Application;
import com.happytails.adoption.entity.ApplicationAnswers;
import com.happytails.adoption.entity.User;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.enums.HousingType;
import com.happytails.adoption.enums.Role;
import com.happytails.adoption.repository.ApplicationAnswersRepository;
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

/** GET /api/admin/applications/{id}, see docs/api/applications.md, section 2. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminApplicationControllerTest {

    private static final String URL = "/api/admin/applications/{id}";
    private static final String MOTIVATION = "Искаме куче, което да ни придружава на разходки.";

    // Seed data (animals_seed_data migration): 1 is Мира
    private static final long MIRA = 1L;

    @Autowired private MockMvc mockMvc;
    @Autowired private ApplicationRepository applicationRepository;
    @Autowired private ApplicationAnswersRepository answersRepository;
    @Autowired private UserRepository userRepository;

    @Test
    void anonymousUserGets401() throws Exception {
        mockMvc
                .perform(get(URL, 1))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    @WithMockUser(roles = "APPLICANT")
    void applicantGets403() throws Exception {
        mockMvc
                .perform(get(URL, 1))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void staffSeesTheApplicationWithAnswersAndAddress() throws Exception {
        User maria = applicant("maria@example.com", "Мария Иванова");
        Application application = application(maria, ApplicationStatus.WAITING);
        answers(application);

        mockMvc
                .perform(get(URL, application.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(application.getId()))
                .andExpect(jsonPath("$.applicant.id").value(maria.getId()))
                .andExpect(jsonPath("$.applicant.fullName").value("Мария Иванова"))
                .andExpect(jsonPath("$.applicant.email").value("maria@example.com"))
                .andExpect(jsonPath("$.animal.id").value(MIRA))
                .andExpect(jsonPath("$.animal.name").value("Мира"))
                .andExpect(jsonPath("$.status").value("WAITING"))
                .andExpect(jsonPath("$.submittedAt").exists())
                .andExpect(jsonPath("$.answers.housingType").value("HOUSE"))
                .andExpect(jsonPath("$.answers.hasYard").value(true))
                .andExpect(jsonPath("$.answers.hasChildrenUnder6").value(false))
                .andExpect(jsonPath("$.answers.hasCats").value(false))
                .andExpect(jsonPath("$.answers.hasDogs").value(true))
                .andExpect(jsonPath("$.answers.hasExperience").value(true))
                .andExpect(jsonPath("$.answers.hoursAlonePerDay").value(4))
                .andExpect(jsonPath("$.answers.motivation").value(MOTIVATION))
                .andExpect(jsonPath("$.address.street").value("ул. Витоша 10"))
                .andExpect(jsonPath("$.address.city").value("София"))
                .andExpect(jsonPath("$.address.municipality").value("Столична"))
                .andExpect(jsonPath("$.distanceKm").value(12.4))
                .andExpect(jsonPath("$.rejectionReason").value(nullValue()));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminSeesTheApplicationToo() throws Exception {
        Application application =
                application(applicant("maria@example.com", "Мария Иванова"), ApplicationStatus.WAITING);
        answers(application);

        mockMvc.perform(get(URL, application.getId())).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void rejectedApplicationShowsTheReason() throws Exception {
        Application application =
                application(applicant("maria@example.com", "Мария Иванова"), ApplicationStatus.REJECTED);
        application.setRejectionReason("Адресът е твърде далече.");
        applicationRepository.saveAndFlush(application);
        answers(application);

        mockMvc
                .perform(get(URL, application.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.rejectionReason").value("Адресът е твърде далече."));
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void unknownApplicationReturns404() throws Exception {
        mockMvc
                .perform(get(URL, 999999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("APPLICATION_NOT_FOUND"));
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void idThatIsNotANumberReturns400() throws Exception {
        mockMvc
                .perform(get(URL, "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    private User applicant(String email, String fullName) {
        return userRepository.saveAndFlush(
                new User(email, "hash", fullName, Role.APPLICANT, Instant.parse("2026-11-01T10:00:00Z")));
    }

    private Application application(User applicant, ApplicationStatus status) {
        Application application =
                new Application(
                        applicant.getId(),
                        MIRA,
                        "ул. Витоша 10",
                        "София",
                        "Столична",
                        Instant.parse("2026-11-12T10:15:00Z"));
        application.setStatus(status);
        application.setLocation(42.70, 23.32, 12.4);
        return applicationRepository.saveAndFlush(application);
    }

    private void answers(Application application) {
        answersRepository.saveAndFlush(
                new ApplicationAnswers(
                        application, HousingType.HOUSE, true, false, false, true, true, 4, MOTIVATION));
    }
}