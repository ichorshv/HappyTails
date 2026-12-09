package com.happytails.adoption.dto;

import com.happytails.adoption.enums.ApplicationStatus;
import java.time.Instant;

/**
 * One application with everything the staff needs to decide: who applied, for which animal, the
 * questionnaire answers and the address (docs/api/applications.md, section 2).
 */
public record StaffApplicationDetailsResponse(
        Long id,
        Applicant applicant,
        AnimalRef animal,
        ApplicationStatus status,
        Instant submittedAt,
        QuestionnaireAnswers answers,
        ApplicationAddress address,
        Double distanceKm,
        String rejectionReason) {

    public record Applicant(Long id, String fullName, String email) {}

    public record AnimalRef(Long id, String name) {}
}