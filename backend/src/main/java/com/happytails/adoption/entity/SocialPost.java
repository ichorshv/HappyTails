package com.happytails.adoption.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** The Facebook post of an animal: at most one per animal. */
@Entity
@Table(name = "social_post")
public class SocialPost {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "animal_id", nullable = false, unique = true)
  private Long animalId;

  /** The id Facebook gave the post, e.g. "123456789_987654321". */
  @Column(name = "post_id", nullable = false, length = 100)
  private String postId;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  protected SocialPost() {}

  public SocialPost(Long animalId, String postId, Instant createdAt) {
    this.animalId = animalId;
    this.postId = postId;
    this.createdAt = createdAt;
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

  public Instant getCreatedAt() {
    return createdAt;
  }
}
