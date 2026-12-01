package com.happytails.adoption.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WelcomeEmailListenerTest {

  private final NotificationService notificationService = mock(NotificationService.class);
  private final WelcomeEmailListener listener = new WelcomeEmailListener(notificationService);

  @Test
  @DisplayName("Sends the welcome email to the new user with their name")
  void sendsWelcomeEmail() {
    listener.onUserRegistered(new UserRegistered(5L, "maria@example.com", "Мария Иванова"));

    verify(notificationService)
        .send("USER_REGISTERED", "maria@example.com", Map.of("fullName", "Мария Иванова"));
  }

  @Test
  @DisplayName("A failed email does not break the registration")
  void failedEmailIsOnlyLogged() {
    doThrow(new IllegalStateException("SMTP down"))
        .when(notificationService)
        .send(anyString(), anyString(), anyMap());

    assertDoesNotThrow(
        () ->
            listener.onUserRegistered(
                new UserRegistered(5L, "maria@example.com", "Мария Иванова")));
  }
}
