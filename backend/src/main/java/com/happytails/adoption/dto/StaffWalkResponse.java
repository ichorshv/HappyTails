package com.happytails.adoption.dto;

import com.happytails.adoption.entity.Walk;
import com.happytails.adoption.enums.WalkStatus;
import java.time.Instant;

/** One walk as staff see it in the daily schedule (docs/api/walks.md, section 5). */
public record StaffWalkResponse(
    Long id,
    Long applicationId,
    AnimalRef animal,
    ApplicantRef applicant,
    Instant startsAt,
    Instant endsAt,
    WalkStatus status) {

  public record AnimalRef(Long id, String name) {}

  public record ApplicantRef(Long id, String fullName) {}

  public static StaffWalkResponse from(Walk walk, String animalName, String applicantName) {
    return new StaffWalkResponse(
        walk.getId(),
        walk.getApplicationId(),
        new AnimalRef(walk.getAnimalId(), animalName),
        new ApplicantRef(walk.getApplicantId(), applicantName),
        walk.getStartsAt(),
        walk.getEndsAt(),
        walk.getStatus());
  }
}
