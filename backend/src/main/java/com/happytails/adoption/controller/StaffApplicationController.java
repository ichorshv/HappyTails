package com.happytails.adoption.controller;

import com.happytails.adoption.dto.StaffApplicationDecisionRequest;
import com.happytails.adoption.dto.StaffApplicationDecisionResponse;
import com.happytails.adoption.entity.Application;
import com.happytails.adoption.exception.ApiException;
import com.happytails.adoption.service.StaffApplicationDecisionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/staff/applications")
public class StaffApplicationController {

  private final StaffApplicationDecisionService decisionService;

  public StaffApplicationController(StaffApplicationDecisionService decisionService) {
    this.decisionService = decisionService;
  }

  @PostMapping("/{id}/decision")
  public StaffApplicationDecisionResponse decide(
      @PathVariable Long id, @Valid @RequestBody StaffApplicationDecisionRequest request) {

    String decision = request.decision();

    if (decision == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DECISION", "Decision is required.");
    }

    Application application;
    String message;

    switch (decision) {
      case "APPROVE" -> {
        application = decisionService.approve(id);
        message = "Application approved successfully.";
      }
      case "REJECT" -> {
        if (request.reason() == null || request.reason().isBlank()) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST, "REJECTION_REASON_REQUIRED", "Rejection reason is required.");
        }

        application = decisionService.reject(id, request.reason());
        message = "Application rejected successfully.";
      }
      default ->
          throw new ApiException(
              HttpStatus.BAD_REQUEST, "INVALID_DECISION", "Decision must be APPROVE or REJECT.");
    }

    return new StaffApplicationDecisionResponse(
        application.getId(), application.getStatus(), message);
  }

  @PostMapping("/{id}/complete")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void complete(@PathVariable Long id) {
    decisionService.complete(id);
  }
}
