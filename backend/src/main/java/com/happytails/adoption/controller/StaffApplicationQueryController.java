package com.happytails.adoption.controller;

import com.happytails.adoption.dto.StaffApplicationResponse;
import com.happytails.adoption.dto.StaffQueueAnimalResponse;
import com.happytails.adoption.service.StaffApplicationQueryService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Queues of applications for the staff screen (STAFF and ADMIN, see SecurityConfig and
 * docs/api/queue.md, 7.1 and 7.2). The decisions themselves are in StaffApplicationController.
 */
@RestController
@RequestMapping("/api/staff/applications")
public class StaffApplicationQueryController {

  private final StaffApplicationQueryService queryService;

  public StaffApplicationQueryController(StaffApplicationQueryService queryService) {
    this.queryService = queryService;
  }

  @GetMapping("/animals")
  public List<StaffQueueAnimalResponse> animals() {
    return queryService.animalsWithQueue();
  }

  @GetMapping
  public List<StaffApplicationResponse> queue(@RequestParam Long animalId) {
    return queryService.queue(animalId);
  }
}
