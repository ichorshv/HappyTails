package com.happytails.adoption.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EmailTemplateRendererTest {

  private final EmailTemplateRenderer renderer = new EmailTemplateRenderer();

  @Test
  @DisplayName("WALK_BOOKED shows the animal and the time in Sofia time")
  void walkBooked() {
    EmailMessage message =
        renderer.render(
            "WALK_BOOKED",
            Map.of("animalName", "Рекс", "startsAt", Instant.parse("2026-11-17T07:00:00Z")));

    assertEquals("Разходката ви е запазена", message.subject());
    assertTrue(message.htmlBody().contains("Рекс"));
    assertTrue(message.htmlBody().contains("17.11.2026 09:00"));
  }

  @Test
  @DisplayName("USER_REGISTERED greets the user by name and escapes it")
  void userRegistered() {
    EmailMessage message = renderer.render("USER_REGISTERED", Map.of("fullName", "Мария <b>"));

    assertEquals("Добре дошли в HappyTails", message.subject());
    assertTrue(message.htmlBody().contains("Здравейте, Мария &lt;b&gt;!"));
    assertTrue(message.htmlBody().contains("Благодарим ви, че се регистрирахте"));
  }

  @Test
  @DisplayName("The styled emails load the logo from the site address")
  void logoComesFromSiteUrl() {
    EmailMessage message =
        new EmailTemplateRenderer("https://happytails.bg/")
            .render("USER_REGISTERED", Map.of("fullName", "Мария"));

    assertTrue(message.htmlBody().contains("src=\"https://happytails.bg/email/logo.png\""));
  }

  @Test
  @DisplayName("WALK_CANCELLED has its own subject")
  void walkCancelled() {
    EmailMessage message =
        renderer.render(
            "WALK_CANCELLED",
            Map.of("animalName", "Рекс", "startsAt", Instant.parse("2026-11-17T07:00:00Z")));

    assertEquals("Разходката ви е отменена", message.subject());
  }

  @Test
  @DisplayName("APPLICATION_RECEIVED shows the application number, the animal and the position")
  void applicationReceived() {
    EmailMessage message =
        renderer.render(
            "APPLICATION_RECEIVED",
            Map.of("animalName", "Рекс", "applicationId", 15L, "position", 3));

    assertEquals("Получихме заявлението ви", message.subject());
    assertTrue(message.htmlBody().contains("Рекс"));
    assertTrue(message.htmlBody().contains("Номер на заявлението: 15"));
    assertTrue(message.htmlBody().contains("Позиция в опашката: 3"));
  }

  @Test
  @DisplayName("APPLICATION_REJECTED explains the reason")
  void applicationRejected() {
    EmailMessage message =
        renderer.render(
            "APPLICATION_REJECTED",
            Map.of("animalName", "Рекс", "reason", "Животното не е подходящо за дом с котки."));

    assertEquals("Заявлението ви не беше прието", message.subject());
    assertTrue(message.htmlBody().contains("Рекс"));
    assertTrue(message.htmlBody().contains("Животното не е подходящо за дом с котки."));
  }

  @Test
  @DisplayName("HTML in parameters is escaped")
  void escapesHtml() {
    EmailMessage message =
        renderer.render(
            "WALK_BOOKED",
            Map.of("animalName", "<b>Рекс</b>", "startsAt", Instant.parse("2026-11-17T07:00:00Z")));

    assertFalse(message.htmlBody().contains("<b>"));
    assertTrue(message.htmlBody().contains("&lt;b&gt;"));
  }

  @Test
  @DisplayName("HTML in the rejection reason is escaped")
  void escapesHtmlInTheReason() {
    EmailMessage message =
        renderer.render(
            "APPLICATION_REJECTED", Map.of("animalName", "Рекс", "reason", "<script>x</script>"));

    assertFalse(message.htmlBody().contains("<script>"));
    assertTrue(message.htmlBody().contains("&lt;script&gt;"));
  }

  @Test
  @DisplayName("An unknown template is rejected")
  void unknownTemplate() {
    assertThrows(IllegalArgumentException.class, () -> renderer.render("NOPE", Map.of()));
  }

  @Test
  void rendersQueueYourTurnEmailWithDeadline() {
    EmailTemplateRenderer renderer = new EmailTemplateRenderer();

    Instant deadline = Instant.parse("2026-12-02T12:00:00Z");

    EmailMessage message =
        renderer.render(
            "QUEUE_YOUR_TURN",
            Map.of("animalName", "Рекс", "applicationId", 15L, "deadline", deadline));

    assertEquals("Ваш ред е за осиновяване – HappyTails", message.subject());

    assertTrue(message.htmlBody().contains("Рекс"));
    assertTrue(message.htmlBody().contains("15"));
    assertTrue(message.htmlBody().contains("02.12.2026 14:00"));
    assertTrue(message.htmlBody().contains("HappyTails"));
  }

  @Test
  void rendersQueuePositionUpdatedEmail() {
    EmailTemplateRenderer renderer = new EmailTemplateRenderer();

    EmailMessage message =
        renderer.render(
            "QUEUE_POSITION_UPDATED",
            Map.of("animalName", "Рекс", "applicationId", 15L, "position", 2));

    assertEquals("Промяна в позицията Ви – HappyTails", message.subject());
    assertTrue(message.htmlBody().contains("Рекс"));
    assertTrue(message.htmlBody().contains("15"));
    assertTrue(message.htmlBody().contains("2"));
  }

  @Test
  void rendersApplicationApprovedEmail() {
    EmailTemplateRenderer renderer = new EmailTemplateRenderer();

    EmailMessage message =
        renderer.render("APPLICATION_APPROVED", Map.of("animalName", "Рекс", "applicationId", 15L));

    assertEquals("Заявлението Ви е одобрено – HappyTails", message.subject());
    assertTrue(message.htmlBody().contains("Рекс"));
    assertTrue(message.htmlBody().contains("15"));
    assertTrue(message.htmlBody().contains("одобрено"));
  }

  @Test
  void rendersAnimalReservedEmail() {
    EmailTemplateRenderer renderer = new EmailTemplateRenderer();

    EmailMessage message =
        renderer.render("ANIMAL_RESERVED", Map.of("animalName", "Рекс", "applicationId", 16L));

    assertEquals("Животното, за което чакате, е резервирано – HappyTails", message.subject());
    assertTrue(message.htmlBody().contains("Рекс"));
    assertTrue(message.htmlBody().contains("16"));
    assertTrue(message.htmlBody().contains("резерва"));
  }

  @Test
  void rendersApplicationExpiredEmail() {
    EmailTemplateRenderer renderer = new EmailTemplateRenderer();

    EmailMessage message =
        renderer.render("APPLICATION_EXPIRED", Map.of("animalName", "Рекс", "applicationId", 15L));

    assertEquals("Срокът на заявлението Ви изтече – HappyTails", message.subject());
    assertTrue(message.htmlBody().contains("Рекс"));
    assertTrue(message.htmlBody().contains("15"));
    assertTrue(message.htmlBody().contains("изтече"));
  }

  @Test
  void applicationReceivedWithDeadlineShowsExpirationTime() {
    EmailTemplateRenderer renderer = new EmailTemplateRenderer();

    Instant deadline = Instant.parse("2026-12-02T11:30:00Z");

    EmailMessage message =
        renderer.render(
            "APPLICATION_RECEIVED",
            Map.of("animalName", "Rex", "applicationId", 42L, "position", 1, "deadline", deadline));

    assertTrue(message.htmlBody().contains("02.12.2026 13:30"));
    assertTrue(message.htmlBody().contains("Вие сте първи в опашката"));
  }

  @Test
  void applicationReceivedWithoutDeadlineDoesNotShowExpirationText() {
    EmailTemplateRenderer renderer = new EmailTemplateRenderer();

    EmailMessage message =
        renderer.render(
            "APPLICATION_RECEIVED",
            Map.of("animalName", "Rex", "applicationId", 42L, "position", 2));

    assertFalse(message.htmlBody().contains("Вие сте първи в опашката"));
    assertFalse(message.htmlBody().contains("необходимите действия до"));
  }
}
