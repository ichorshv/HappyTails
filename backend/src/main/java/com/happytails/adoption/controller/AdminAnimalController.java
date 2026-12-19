package com.happytails.adoption.controller;

import com.happytails.adoption.dto.AdminAnimalSummaryResponse;
import com.happytails.adoption.dto.AnimalDetailsResponse;
import com.happytails.adoption.dto.AnimalRequest;
import com.happytails.adoption.dto.PageResponse;
import com.happytails.adoption.enums.AnimalStatus;
import com.happytails.adoption.exception.ApiException;
import com.happytails.adoption.service.AnimalAdminService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/animals")
public class AdminAnimalController {
  private final AnimalAdminService adminService;

  public AdminAnimalController(AnimalAdminService adminService) {
    this.adminService = adminService;
  }

  @GetMapping
  public PageResponse<AdminAnimalSummaryResponse> getAll(
      @RequestParam(required = false) AnimalStatus status,
      @RequestParam(defaultValue = "0") int page) {
    if (page < 0) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "VALIDATION_ERROR",
          "Номерът на страницата не може да е отрицателен.");
    }
    return adminService.findAll(status, page);
  }

  @GetMapping("/{id}")
  public AnimalDetailsResponse getOne(@PathVariable Long id) {
    return adminService.findById(id);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public AnimalDetailsResponse create(@Valid @RequestBody AnimalRequest request) {
    return adminService.create(request);
  }

  @PutMapping("/{id}")
  public AnimalDetailsResponse update(
      @PathVariable Long id, @Valid @RequestBody AnimalRequest request) {
    return adminService.update(id, request);
  }

  @PostMapping("/{id}/publish")
  public AnimalDetailsResponse publish(@PathVariable Long id) {
    return adminService.publish(id);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable Long id) {
    adminService.delete(id);
  }

  @PostMapping("/{id}/unpublish")
  public AnimalDetailsResponse unpublish(@PathVariable Long id) {
    return adminService.unpublish(id);
  }
}
