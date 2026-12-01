package com.happytails.adoption.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.happytails.adoption.dto.Coordinates;
import com.happytails.adoption.entity.Application;
import com.happytails.adoption.entity.User;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.enums.Role;
import com.happytails.adoption.repository.ApplicationRepository;
import com.happytails.adoption.repository.UserRepository;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

/**
 * The delayed address check with the real database: the status and the reason of a rejection must
 * really be saved, because the email to the applicant uses the saved reason.
 */
@SpringBootTest
@Transactional
class PendingAddressCheckIntegrationTest {

  private static final long ANIMAL_ID = 1L;

  @Autowired private PendingAddressCheckService pendingAddressCheckService;
  @Autowired private UserRepository userRepository;
  @Autowired private ApplicationRepository applicationRepository;
  @Autowired private EntityManager entityManager;

  @MockitoBean private GeocodingService geocodingService;

  @Test
  @DisplayName("An address that is not found rejects the application and saves the reason")
  void notFoundAddressKeepsTheReason() {
    Application application = givenSubmittedApplication("Столична");
    when(geocodingService.geocode(anyString())).thenReturn(Optional.empty());

    pendingAddressCheckService.checkAddress(application.getId());

    Application reloaded = reload(application);
    assertThat(reloaded.getStatus()).isEqualTo(ApplicationStatus.REJECTED);
    assertThat(reloaded.getRejectionReason()).isEqualTo("Адресът не беше намерен на картата.");
  }

  @Test
  @DisplayName("An address that is too far rejects the application and saves the explanation")
  void tooFarAddressKeepsTheReason() {
    // Plovdiv is about 130 km from the shelter, and "Марица" is not an allowed municipality.
    Application application = givenSubmittedApplication("Марица");
    when(geocodingService.geocode(anyString()))
        .thenReturn(Optional.of(new Coordinates(42.1354, 24.7453)));

    pendingAddressCheckService.checkAddress(application.getId());

    Application reloaded = reload(application);
    assertThat(reloaded.getStatus()).isEqualTo(ApplicationStatus.REJECTED);
    assertThat(reloaded.getRejectionReason()).startsWith("Адресът ви е твърде далеч от приюта");
    assertThat(reloaded.getLatitude()).isNull();
  }

  private Application givenSubmittedApplication(String municipality) {
    User user =
        userRepository.save(
            new User(
                "pending-" + UUID.randomUUID() + "@example.com",
                "test-password-hash",
                "Test User",
                Role.APPLICANT,
                Instant.parse("2026-11-01T10:00:00Z")));
    return applicationRepository.saveAndFlush(
        new Application(
            user.getId(), ANIMAL_ID, "ул. Витоша 10", "София", municipality, Instant.now()));
  }

  // Writes everything to the database and reads the application again from there.
  private Application reload(Application application) {
    entityManager.flush();
    entityManager.clear();
    return applicationRepository.findById(application.getId()).orElseThrow();
  }
}
