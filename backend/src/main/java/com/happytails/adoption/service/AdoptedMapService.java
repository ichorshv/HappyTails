package com.happytails.adoption.service;

import com.happytails.adoption.dto.AdoptedMapPoint;
import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.Application;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.repository.ApplicationRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Points for the map of adopted animals: one for each completed application whose address was
 * geocoded.
 */
@Service
public class AdoptedMapService {

  private final ApplicationRepository applicationRepository;
  private final AnimalCatalogService animalCatalogService;

  public AdoptedMapService(
      ApplicationRepository applicationRepository, AnimalCatalogService animalCatalogService) {
    this.applicationRepository = applicationRepository;
    this.animalCatalogService = animalCatalogService;
  }

  /**
   * @return the adopted animals with the rounded coordinates of their new home, sorted by name;
   *     applications without coordinates are left out
   */
  @Transactional(readOnly = true)
  public List<AdoptedMapPoint> points() {
    List<Application> adopted =
        applicationRepository.findByStatusIn(List.of(ApplicationStatus.COMPLETED)).stream()
            .filter(a -> a.getLatitude() != null && a.getLongitude() != null)
            .toList();

    Set<Long> animalIds =
        adopted.stream().map(Application::getAnimalId).collect(Collectors.toSet());
    Map<Long, Animal> animals = animalCatalogService.findByIds(animalIds);

    return adopted.stream()
        .filter(a -> animals.containsKey(a.getAnimalId()))
        .map(
            a ->
                new AdoptedMapPoint(
                    a.getAnimalId(),
                    animals.get(a.getAnimalId()).getName(),
                    round(a.getLatitude()),
                    round(a.getLongitude())))
        .sorted(
            Comparator.comparing(AdoptedMapPoint::animalName)
                .thenComparing(AdoptedMapPoint::animalId))
        .toList();
  }

  /** About 1 km precision: 2 decimal places of a degree. */
  private static double round(double degrees) {
    return BigDecimal.valueOf(degrees).setScale(2, RoundingMode.HALF_UP).doubleValue();
  }
}
