package com.happytails.adoption.dto;

import com.happytails.adoption.enums.ApplicationStatus;
import java.time.Instant;
import java.util.List;

/**
 * One application in the queue of an animal, as the staff sees it. {@code position} is the place in
 * the queue (1 is first) and is null for finished applications. {@code actions} lists what the
 * staff can do with it now: APPROVE, REJECT and COMPLETE, following the allowed status changes.
 */
public record StaffApplicationResponse(
    Long id,
    Integer position,
    Long applicantId,
    String applicantName,
    String applicantEmail,
    ApplicationStatus status,
    String city,
    String municipality,
    Double distanceKm,
    Instant submittedAt,
    Instant turnDeadline,
    String rejectionReason,
    List<String> actions) {}
