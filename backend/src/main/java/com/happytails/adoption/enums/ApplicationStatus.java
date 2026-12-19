package com.happytails.adoption.enums;

import java.util.Set;

public enum ApplicationStatus {
  SUBMITTED,
  WAITING,
  YOUR_TURN,
  WALK_SCHEDULED,
  APPROVED,
  COMPLETED,
  REJECTED,
  WITHDRAWN,
  EXPIRED;

  public static final Set<ApplicationStatus> ACTIVE =
      Set.of(SUBMITTED, WAITING, YOUR_TURN, WALK_SCHEDULED, APPROVED);

  public static final Set<ApplicationStatus> IN_QUEUE = Set.of(WAITING, YOUR_TURN, WALK_SCHEDULED);
}
