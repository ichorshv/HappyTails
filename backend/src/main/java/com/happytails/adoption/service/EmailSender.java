package com.happytails.adoption.service;

import java.util.Map;

/**
 * Actually delivers an email (log, SMTP or Brevo). Business code uses NotificationService instead.
 */
public interface EmailSender {

  void send(String template, String recipient, Map<String, Object> parameters);
}
