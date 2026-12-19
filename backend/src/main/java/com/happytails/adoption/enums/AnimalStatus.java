package com.happytails.adoption.enums;

public enum AnimalStatus {
  DRAFT,
  AVAILABLE,
  RESERVED,
  ADOPTED;

  public boolean canChangeTo(AnimalStatus next) {
    return switch (this) {
      case DRAFT -> next == AVAILABLE;
      case AVAILABLE -> next == RESERVED || next == DRAFT;
      case RESERVED -> next == AVAILABLE || next == ADOPTED;
      case ADOPTED -> false;
    };
  }
}
