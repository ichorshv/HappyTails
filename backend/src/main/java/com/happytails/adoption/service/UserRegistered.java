package com.happytails.adoption.service;

/** Published when a new applicant account is saved; the welcome email listens for it. */
public record UserRegistered(Long userId, String email, String fullName) {}
