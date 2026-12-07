package com.happytails.adoption.dto;

import com.happytails.adoption.entity.Walk;
import com.happytails.adoption.enums.WalkStatus;
import java.time.Instant;

/** One walk as staff see it in the admin list. */
public record StaffWalkResponse(
    Long id,
    Long applicationId,
    AnimalRef animal,
    ApplicantRef applicant,
    Instant startsAt,
    Instant endsAt,
    WalkStatus status) {

  public record AnimalRef(Long id, String name) {}

  public record ApplicantRef(Long id, String name, String email) {}

  public static StaffWalkResponse from(
      Walk walk, String animalName, String applicantName, String applicantEmail) {
    return new StaffWalkResponse(
        walk.getId(),
        walk.getApplicationId(),
        new AnimalRef(walk.getAnimalId(), animalName),
        new ApplicantRef(walk.getApplicantId(), applicantName, applicantEmail),
        walk.getStartsAt(),
        walk.getEndsAt(),
        walk.getStatus());
  }
}
