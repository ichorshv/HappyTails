package com.happytails.adoption.service;

import java.time.Instant;

/** Published after a walk is booked; the walk email listens for it. */
public record WalkBooked(Long walkId, Long applicantId, Long animalId, Instant startsAt) {}
