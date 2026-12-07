package com.happytails.adoption.dto;

import com.happytails.adoption.enums.ApplicationStatus;
import java.time.Instant;

public record MyApplicationResponse(
    Long id,
    Long animalId,
    String animalName,
    ApplicationStatus status,
    int queuePosition,
    Instant deadline,
    Instant submittedAt) {}
