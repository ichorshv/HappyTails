package com.happytails.adoption.controller;

import com.happytails.adoption.dto.ApplicationCreatedResponse;
import com.happytails.adoption.dto.ApplicationRequest;
import com.happytails.adoption.dto.ApplicationStatusResponse;
import com.happytails.adoption.dto.ApplicationWithdrawalResponse;
import com.happytails.adoption.entity.Application;
import com.happytails.adoption.service.ApplicationStatusService;
import com.happytails.adoption.service.ApplicationSubmissionService;
import com.happytails.adoption.service.ApplicationWithdrawalService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

  private final ApplicationStatusService applicationStatusService;
  private final ApplicationSubmissionService applicationSubmissionService;
  private final ApplicationWithdrawalService applicationWithdrawalService;

  public ApplicationController(
      ApplicationStatusService applicationStatusService,
      ApplicationSubmissionService applicationSubmissionService,
      ApplicationWithdrawalService applicationWithdrawalService) {
    this.applicationStatusService = applicationStatusService;
    this.applicationSubmissionService = applicationSubmissionService;
    this.applicationWithdrawalService = applicationWithdrawalService;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public ApplicationCreatedResponse submit(@Valid @RequestBody ApplicationRequest request) {
    return applicationSubmissionService.submit(request);
  }

  @GetMapping("/{id}/status")
  public ApplicationStatusResponse getStatus(@PathVariable Long id) {
    return applicationStatusService.getStatus(id);
  }

  @PostMapping("/{id}/withdraw")
  public ApplicationWithdrawalResponse withdraw(@PathVariable Long id) {
    Application application = applicationWithdrawalService.withdraw(id);

    return new ApplicationWithdrawalResponse(
        application.getId(), application.getStatus(), "Application withdrawn successfully.");
  }
}
