package com.happytails.adoption.service;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

/** Turns a template name and its parameters into the subject and body of an email. */
@Component
public class EmailTemplateRenderer {

  private static final DateTimeFormatter DATE_TIME =
      DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZoneId.of("Europe/Sofia"));

  private static final String DEFAULT_SITE_URL = "http://localhost";

  /** Where the logo of the styled emails is loaded from. */
  private final String logoUrl;

  public EmailTemplateRenderer() {
    this(DEFAULT_SITE_URL);
  }

  @Autowired
  public EmailTemplateRenderer(@Value("${app.site-url:" + DEFAULT_SITE_URL + "}") String siteUrl) {
    String base = siteUrl.endsWith("/") ? siteUrl.substring(0, siteUrl.length() - 1) : siteUrl;
    this.logoUrl = base + "/email/logo.png";
  }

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

      case "ANIMAL_RESERVED" ->
          new EmailMessage(
              "Животното, за което чакате, е резервирано – HappyTails",
              paragraph(
                  "Здравейте! Животното "
                      + value(parameters, "animalName")
                      + " беше резервирано за друг кандидат. Заявление №"
                      + value(parameters, "applicationId")
                      + " остава в опашката като резерва. Ако осиновяването не се осъществи,"
                      + " ще Ви пишем, когато дойде Вашият ред. Ако осиновяването приключи,"
                      + " заявлението Ви ще бъде затворено."));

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
              styled(
                  "Здравейте, " + value(parameters, "fullName") + "!",
                  "<p style=\"margin:0 0 16px\">Благодарим ви, че се регистрирахте в Happy Tails."
                      + "</p>"
                      + "<p style=\"margin:0 0 16px\">Вече можете да разгледате животните в"
                      + " приюта и да подадете заявление за осиновяване. Ще ви пишем на този"
                      + " адрес при всяка промяна по заявленията ви.</p>"
                      + "<p style=\"margin:0\">Поздрави,<br>Екипът на Happy Tails</p>"));

      default -> throw new IllegalArgumentException("Unknown email template: " + template);
    };
  }

  /**
   * Email in the look of the site: the logo and name of the shelter, a white card on the light page
   * colour, text in the site's dark teal and a short footer. Styles are inline because most email
   * clients ignore style sheets.
   */
  private String styled(String greeting, String content) {
    return "<!doctype html><html><body style=\"margin:0;padding:0;background:#f3f3f3\">"
        + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\""
        + " style=\"background:#f3f3f3;padding:40px 16px;font-family:Nunito,'Helvetica Neue',"
        + "Helvetica,Arial,sans-serif\"><tr><td align=\"center\">"
        + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\""
        + " style=\"max-width:520px\">"
        + "<tr><td align=\"center\" style=\"padding:0 8px 16px;font-size:18px;font-weight:700;"
        + "color:#013740;text-align:center\">"
        + "<img src=\""
        + HtmlUtils.htmlEscape(logoUrl)
        + "\" width=\"34\" height=\"40\" alt=\"\" style=\"vertical-align:middle;"
        + "margin-right:8px;border:0\">Happy Tails</td></tr>"
        + "<tr><td align=\"center\" style=\"background:#ffffff;border-radius:16px;padding:32px;"
        + "text-align:center;"
        + "font-size:15px;"
        + "line-height:1.6;color:#23393f\">"
        + "<p style=\"margin:0 0 20px;font-size:18px;font-weight:700;color:#013740;"
        + "text-align:center\">"
        + greeting
        + "</p>"
        + content
        + "</td></tr>"
        + "<tr><td align=\"center\" style=\"padding:16px 8px 0;font-size:12px;line-height:1.5;"
        + "color:#6b7c80;text-align:center\">"
        + "Получавате този имейл, защото имате профил в Happy Tails.</td></tr>"
        + "</table></td></tr></table></body></html>";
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
