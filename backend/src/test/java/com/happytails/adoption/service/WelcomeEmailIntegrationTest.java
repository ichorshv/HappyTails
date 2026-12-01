package com.happytails.adoption.service;

import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.happytails.adoption.repository.UserRepository;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Not @Transactional: the welcome email is sent only after the registration commits. */
@SpringBootTest
@AutoConfigureMockMvc
class WelcomeEmailIntegrationTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private UserRepository userRepository;

  @MockitoBean private NotificationService notificationService;

  private final String email = "welcome-" + UUID.randomUUID() + "@example.com";

  @AfterEach
  void deleteUser() {
    userRepository.findByEmail(email).ifPresent(userRepository::delete);
  }

  private ResultActions register(String address) throws Exception {
    String body =
        """
        {"email": "%s", "password": "Parola123", "fullName": "Мария Иванова",
         "city": "София", "municipality": "Столична"}
        """
            .formatted(address);
    return mockMvc.perform(
        post("/api/auth/register")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(body));
  }

  @Test
  @DisplayName("Registration sends the welcome email")
  void registrationSendsWelcomeEmail() throws Exception {
    register(email).andExpect(status().isCreated());

    verify(notificationService).send("USER_REGISTERED", email, Map.of("fullName", "Мария Иванова"));
  }

  @Test
  @DisplayName("A registration with a taken email sends no welcome email")
  void takenEmailSendsNothing() throws Exception {
    register(email).andExpect(status().isCreated());
    register(email).andExpect(status().isConflict());

    // Only the first, successful registration sends one.
    verify(notificationService, times(1)).send(eq("USER_REGISTERED"), anyString(), anyMap());
  }
}
