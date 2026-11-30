package com.happytails.adoption.dto;

import com.happytails.adoption.enums.ApplicationStatus;

public record StaffApplicationDecisionResponse(
    Long applicationId, ApplicationStatus status, String message) {}
