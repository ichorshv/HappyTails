package com.happytails.adoption.controller;

import com.happytails.adoption.dto.AdoptedMapPoint;
import com.happytails.adoption.service.AdoptedMapService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Map of the adopted animals for the admin panel (staff and admin). */
@RestController
@RequestMapping("/api/admin/adopted-map")
public class AdminAdoptedMapController {

  private final AdoptedMapService adoptedMapService;

  public AdminAdoptedMapController(AdoptedMapService adoptedMapService) {
    this.adoptedMapService = adoptedMapService;
  }

  @GetMapping
  public List<AdoptedMapPoint> getAll() {
    return adoptedMapService.points();
  }
}
