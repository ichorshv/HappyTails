package com.happytails.adoption.controller;

import com.happytails.adoption.dto.StaffWalkResponse;
import com.happytails.adoption.service.StaffWalkQueryService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Staff and admin only: the rule for /api/staff/** is in SecurityConfig. */
@RestController
@RequestMapping("/api/staff/walks")
public class StaffWalkController {

  private final StaffWalkQueryService queryService;

  public StaffWalkController(StaffWalkQueryService queryService) {
    this.queryService = queryService;
  }

  @GetMapping
  public List<StaffWalkResponse> getBookedWalks() {
    return queryService.findBookedWalks();
  }
}
