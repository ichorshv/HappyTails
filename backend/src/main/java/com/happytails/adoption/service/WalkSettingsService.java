package com.happytails.adoption.service;

import com.happytails.adoption.dto.WalkSettingsDto;
import com.happytails.adoption.entity.WalkSettings;
import com.happytails.adoption.exception.ApiException;
import com.happytails.adoption.repository.WalkSettingsRepository;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads and changes the walk settings (the admin screen). Booked walks are not touched. */
@Service
public class WalkSettingsService {

  private static final long SETTINGS_ID = 1L;
  private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

  private final WalkSettingsRepository settingsRepository;

  public WalkSettingsService(WalkSettingsRepository settingsRepository) {
    this.settingsRepository = settingsRepository;
  }

  @Transactional(readOnly = true)
  public WalkSettingsDto get() {
    return toDto(
        settingsRepository
            .findById(SETTINGS_ID)
            .orElseThrow(() -> new IllegalStateException("Walk settings are missing")));
  }

  /** Saves new settings. The row is locked, so a booking at the same moment waits for it. */
  @Transactional
  public WalkSettingsDto update(WalkSettingsDto request) {
    LocalTime start = LocalTime.parse(request.workStart());
    LocalTime end = LocalTime.parse(request.workEnd());
    if (!start.isBefore(end)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "VALIDATION_ERROR",
          "Началото на работното време трябва да е преди края.");
    }

    WalkSettings settings =
        settingsRepository
            .findForUpdate()
            .orElseThrow(() -> new IllegalStateException("Walk settings are missing"));
    settings.setWorkStart(start);
    settings.setWorkEnd(end);
    settings.setSlotMinutes(request.slotMinutes());
    settings.setStaffCount(request.staffCount());
    return toDto(settingsRepository.save(settings));
  }

  private WalkSettingsDto toDto(WalkSettings settings) {
    return new WalkSettingsDto(
        settings.getWorkStart().format(TIME),
        settings.getWorkEnd().format(TIME),
        settings.getSlotMinutes(),
        settings.getStaffCount());
  }
}
