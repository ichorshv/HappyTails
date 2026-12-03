package com.happytails.adoption.service;

import java.time.Instant;

/** Published after a booked walk is cancelled; the walk email listens for it. */
public record WalkCancelled(Long walkId, Long applicantId, Long animalId, Instant startsAt) {}
