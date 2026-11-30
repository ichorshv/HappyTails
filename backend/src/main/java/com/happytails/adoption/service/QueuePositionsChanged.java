package com.happytails.adoption.service;

import java.util.Map;

public record QueuePositionsChanged(Long animalId, Map<Long, Integer> previousPositions) {

  public QueuePositionsChanged {
    previousPositions = Map.copyOf(previousPositions);
  }
}
