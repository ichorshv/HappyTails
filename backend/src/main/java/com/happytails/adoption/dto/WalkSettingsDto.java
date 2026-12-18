package com.happytails.adoption.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Settings of the walks, used both as the request and the response of /api/admin/walk-settings. */
public record WalkSettingsDto(
    @NotNull @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "must be HH:mm")
        String workStart,
    @NotNull @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "must be HH:mm")
        String workEnd,
    @NotNull @Min(1) Integer slotMinutes,
    @NotNull @Min(1) Integer staffCount) {}
