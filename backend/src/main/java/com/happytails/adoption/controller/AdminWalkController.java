package com.happytails.adoption.controller;

import com.happytails.adoption.dto.StaffWalkResponse;
import com.happytails.adoption.exception.ApiException;
import com.happytails.adoption.service.StaffWalkQueryService;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Daily walk schedule for staff and admin: the rule for /api/admin/** is in SecurityConfig. */
@RestController
@RequestMapping("/api/admin/walks")
public class AdminWalkController {

  private final StaffWalkQueryService queryService;

  public AdminWalkController(StaffWalkQueryService queryService) {
    this.queryService = queryService;
  }

  @GetMapping
  public List<StaffWalkResponse> getDailySchedule(
      @RequestParam(name = "date", required = false) String date) {
    return queryService.findWalksOn(parseDate(date));
  }

  private static LocalDate parseDate(String date) {
    if (date == null || date.isBlank()) {
      throw invalidDate();
    }
    try {
      return LocalDate.parse(date);
    } catch (DateTimeParseException e) {
      throw invalidDate();
    }
  }

  private static ApiException invalidDate() {
    return new ApiException(
        HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Посочете валидна дата във формат ГГГГ-ММ-ДД.");
  }
}
