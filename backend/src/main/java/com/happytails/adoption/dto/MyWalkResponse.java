package com.happytails.adoption.dto;

import com.happytails.adoption.entity.Walk;
import com.happytails.adoption.enums.WalkStatus;
import java.time.Instant;

public record MyWalkResponse(
    Long id,
    Long applicationId,
    AnimalRef animal,
    Instant startsAt,
    Instant endsAt,
    WalkStatus status) {

  public record AnimalRef(Long id, String name) {}

  public static MyWalkResponse from(Walk walk, String animalName) {
    return new MyWalkResponse(
        walk.getId(),
        walk.getApplicationId(),
        new AnimalRef(walk.getAnimalId(), animalName),
        walk.getStartsAt(),
        walk.getEndsAt(),
        walk.getStatus());
  }
}
