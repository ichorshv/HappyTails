package com.happytails.adoption.entity;

import com.happytails.adoption.enums.AnimalStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * The Facebook post of an animal: at most one per animal. It follows the animal's status (ready,
 * reserved, adopted); after an error from Facebook {@code nextAttemptAt} says when to try again.
 */
@Entity
@Table(name = "social_post")
public class SocialPost {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "animal_id", nullable = false, unique = true)
  private Long animalId;

  /** The id Facebook gave the post, e.g. "123456789_987654321"; null until it is posted. */
  @Column(name = "post_id", length = 100)
  private String postId;

  /** The status the post shows now; null while it is not on Facebook yet. */
  @Enumerated(EnumType.STRING)
  @Column(name = "posted_status", length = 20)
  private AnimalStatus postedStatus;

  @Column(nullable = false)
  private int attempts;

  /** When to try again after an error; null when there is nothing to do. */
  @Column(name = "next_attempt_at")
  private Instant nextAttemptAt;

  @Column(name = "last_error", length = 1000)
  private String lastError;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  protected SocialPost() {}

  /** A post that is still to be published. */
  public SocialPost(Long animalId, Instant createdAt) {
    this.animalId = animalId;
    this.createdAt = createdAt;
  }

  /** The post was published and shows the given status. */
  public void markPublished(String postId, AnimalStatus status) {
    this.postId = postId;
    markShown(status);
  }

  /** The post was changed and now shows the given status. */
  public void markShown(AnimalStatus status) {
    this.postedStatus = status;
    this.attempts = 0;
    this.nextAttemptAt = null;
    this.lastError = null;
  }

  /** Records a failed attempt: either schedules the next one or gives up for good. */
  public void markFailed(String error, Instant nextAttempt, boolean giveUp) {
    this.attempts++;
    this.lastError = error;
    this.nextAttemptAt = giveUp ? null : nextAttempt;
  }

  /** Nothing more to do, e.g. the animal was reserved before its first post succeeded. */
  public void stopRetrying() {
    this.nextAttemptAt = null;
  }

  public Long getId() {
    return id;
  }

  public Long getAnimalId() {
    return animalId;
  }

  public String getPostId() {
    return postId;
  }

  public AnimalStatus getPostedStatus() {
    return postedStatus;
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
}
