package com.happytails.adoption.service;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

/** Turns a template name and its parameters into the subject and body of an email. */
@Component
public class EmailTemplateRenderer {

  private static final DateTimeFormatter DATE_TIME =
      DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZoneId.of("Europe/Sofia"));

  public EmailMessage render(String template, Map<String, Object> parameters) {
    return switch (template) {
      case "QUEUE_POSITION_UPDATED" ->
          new EmailMessage(
              "Промяна в позицията Ви – HappyTails",
              paragraph(
                  "Здравейте! Позицията на заявление №"
                      + value(parameters, "applicationId")
                      + " за "
                      + value(parameters, "animalName")
                      + " е актуализирана. Текуща позиция в опашката: "
                      + value(parameters, "position")
                      + "."));

      case "APPLICATION_APPROVED" ->
          new EmailMessage(
              "Заявлението Ви е одобрено – HappyTails",
              paragraph(
                  "Здравейте! Заявление №"
                      + value(parameters, "applicationId")
                      + " за "
                      + value(parameters, "animalName")
                      + " е одобрено. Нашият екип ще Ви предостави информация "
                      + "за следващите стъпки."));

      case "APPLICATION_EXPIRED" ->
          new EmailMessage(
              "Срокът на заявлението Ви изтече – HappyTails",
              paragraph(
                  "Здравейте! Срокът за действие по заявление №"
                      + value(parameters, "applicationId")
                      + " за "
                      + value(parameters, "animalName")
                      + " изтече. Заявлението вече не е активно."));

      case "QUEUE_YOUR_TURN" ->
          new EmailMessage(
              "Ваш ред е за осиновяване – HappyTails",
              paragraph(
                  "Здравейте! Дойде Вашият ред за "
                      + value(parameters, "animalName")
                      + ". Заявление №"
                      + value(parameters, "applicationId")
                      + ". Моля, предприемете необходимите действия до "
                      + value(parameters, "deadline")
                      + ". След този срок възможността Ви за осиновяване ще изтече."));

      case "WALK_BOOKED" ->
          new EmailMessage(
              "Разходката ви е запазена",
              paragraph(
                  "Здравейте! Запазихте разходка с "
                      + value(parameters, "animalName")
                      + " на "
                      + value(parameters, "startsAt")
                      + "."));
      case "WALK_CANCELLED" ->
          new EmailMessage(
              "Разходката ви е отменена",
              paragraph(
                  "Здравейте! Разходката с "
                      + value(parameters, "animalName")
                      + " на "
                      + value(parameters, "startsAt")
                      + " е отменена."));
      case "APPLICATION_RECEIVED" ->
          new EmailMessage(
              "Получихме заявлението ви",
              paragraph(
                  "Здравейте! Получихме заявлението ви за "
                      + value(parameters, "animalName")
                      + ". Номер на заявлението: "
                      + value(parameters, "applicationId")
                      + ". Позиция в опашката: "
                      + value(parameters, "position")
                      + "."
                      + (parameters.get("deadline") instanceof Instant
                          ? " Вие сте първи в опашката. Моля, предприемете необходимите действия до "
                              + value(parameters, "deadline")
                              + "."
                          : "")));

      case "APPLICATION_REJECTED" ->
          new EmailMessage(
              "Заявлението ви не беше прието",
              paragraph(
                  "Здравейте! Заявлението ви за "
                      + value(parameters, "animalName")
                      + " не беше прието. Причина: "
                      + value(parameters, "reason")));
      case "USER_REGISTERED" ->
          new EmailMessage(
              "Добре дошли в HappyTails",
              "<p>Здравейте, "
                  + value(parameters, "fullName")
                  + "! Регистрацията ви е успешна.</p>"
                  + paragraph(
                      "Вече можете да разгледате животните в приюта и да кандидатствате за"
                          + " осиновяване. Ще ви пишем при всяка промяна по заявленията ви."));

      default -> throw new IllegalArgumentException("Unknown email template: " + template);
    };
  }

  private static String paragraph(String text) {
    return "<p>" + text + "</p><p>HappyTails</p>";
  }

  private static String value(Map<String, Object> parameters, String key) {
    Object value = parameters.get(key);
    if (value == null) {
      return "";
    }
    if (value instanceof Instant instant) {
      return DATE_TIME.format(instant);
    }
    return HtmlUtils.htmlEscape(value.toString());
  }
}
