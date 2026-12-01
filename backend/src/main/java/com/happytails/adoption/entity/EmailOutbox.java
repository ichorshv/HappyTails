package com.happytails.adoption.entity;

import com.happytails.adoption.enums.OutboxStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** An email waiting to be sent. Written in the same transaction as the change that caused it. */
@Entity
@Table(name = "email_outbox")
public class EmailOutbox {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String template;

  @Column(nullable = false)
  private String recipient;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(nullable = false, columnDefinition = "jsonb")
  private Map<String, String> parameters = new HashMap<>();

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private OutboxStatus status = OutboxStatus.PENDING;

  @Column(nullable = false)
  private int attempts;

  @Column(name = "next_attempt_at", nullable = false)
  private Instant nextAttemptAt = Instant.now();

  @Column(name = "last_error")
  private String lastError;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "sent_at")
  private Instant sentAt;

  protected EmailOutbox() {}

  public EmailOutbox(String template, String recipient, Map<String, String> parameters) {
    this.template = template;
    this.recipient = recipient;
    this.parameters = new HashMap<>(parameters);
  }

  public void markSent(Instant now) {
    this.status = OutboxStatus.SENT;
    this.sentAt = now;
    this.attempts++;
    this.lastError = null;
  }

  /** Records a failed attempt: either schedules the next one or gives up for good. */
  public void markFailed(String error, Instant nextAttempt, boolean giveUp) {
    this.attempts++;
    this.lastError = error;
    if (giveUp) {
      this.status = OutboxStatus.FAILED;
    } else {
      this.nextAttemptAt = nextAttempt;
    }
  }

  public Long getId() {
    return id;
  }

  public String getTemplate() {
    return template;
  }

  public String getRecipient() {
    return recipient;
  }

  public Map<String, String> getParameters() {
    return parameters;
  }

  public OutboxStatus getStatus() {
    return status;
  }

  public int getAttempts() {
    return attempts;
  }

  public Instant getNextAttemptAt() {
    return nextAttemptAt;
  }

  public String getLastError() {
    return lastError;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getSentAt() {
    return sentAt;
  }
}
