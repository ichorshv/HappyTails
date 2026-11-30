package com.happytails.adoption.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/** One photo of an animal. The file is on disk; here is only its name. */
@Entity
@Table(name = "animal_photos")
public class AnimalPhoto {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "animal_id", nullable = false)
  private Animal animal;

  @Column(nullable = false, length = 100, unique = true)
  private String fileName;

  @Column(nullable = false, length = 30)
  private String contentType;

  @Column(nullable = false)
  private int sortOrder;

  @Column(nullable = false, updatable = false)
  private Instant createdAt;

  protected AnimalPhoto() {}

  public AnimalPhoto(
      Animal animal, String fileName, String contentType, int sortOrder, Instant createdAt) {
    this.animal = animal;
    this.fileName = fileName;
    this.contentType = contentType;
    this.sortOrder = sortOrder;
    this.createdAt = createdAt;
  }

  public Long getId() {
    return id;
  }

  public Long getAnimalId() {
    return animal.getId();
  }

  public String getFileName() {
    return fileName;
  }

  public String getContentType() {
    return contentType;
  }

  public int getSortOrder() {
    return sortOrder;
  }
}
