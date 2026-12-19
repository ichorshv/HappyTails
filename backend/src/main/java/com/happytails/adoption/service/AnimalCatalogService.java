package com.happytails.adoption.service;

import com.happytails.adoption.dto.AnimalDetailsResponse;
import com.happytails.adoption.dto.AnimalSummaryResponse;
import com.happytails.adoption.dto.PageResponse;
import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.enums.AgeGroup;
import com.happytails.adoption.enums.AnimalSize;
import com.happytails.adoption.enums.AnimalStatus;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.enums.Species;
import com.happytails.adoption.exception.ApiException;
import com.happytails.adoption.mapper.AnimalMapper;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.ApplicationRepository;
import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnimalCatalogService {
  static final int PAGE_SIZE = 12;

  private static final Sort NEWEST_FIRST =
      Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

  private final AnimalRepository animalRepository;
  private final AnimalMapper animalMapper;
  private final AnimalPhotoService photoService;
  private final ApplicationRepository applicationRepository;

  public AnimalCatalogService(
      AnimalRepository animalRepository,
      AnimalMapper animalMapper,
      AnimalPhotoService photoService,
      ApplicationRepository applicationRepository) {
    this.animalRepository = animalRepository;
    this.animalMapper = animalMapper;
    this.photoService = photoService;
    this.applicationRepository = applicationRepository;
  }

  @Transactional(readOnly = true)
  public PageResponse<AnimalSummaryResponse> findAvailable(
      Species species, AgeGroup age, AnimalSize size, int page) {
    int minAgeMonths = age == null ? 0 : age.getMinMonths();
    int maxAgeMonths = age == null ? Integer.MAX_VALUE : age.getMaxMonths();

    Page<Animal> animals =
        animalRepository.findCatalog(
            AnimalStatus.AVAILABLE,
            species,
            size,
            minAgeMonths,
            maxAgeMonths,
            PageRequest.of(page, PAGE_SIZE, NEWEST_FIRST));

    Map<Long, String> mainPhotos =
        photoService.mainPhotoUrls(animals.getContent().stream().map(Animal::getId).toList());

    return new PageResponse<>(
        animals.getContent().stream()
            .map(animal -> animalMapper.toSummary(animal, mainPhotos.get(animal.getId())))
            .toList(),
        animals.getNumber(),
        animals.getTotalElements(),
        animals.getTotalPages());
  }

  @Transactional(readOnly = true)
  public Map<Long, Animal> findByIds(Collection<Long> ids) {
    return animalRepository.findAllById(ids).stream()
        .collect(Collectors.toMap(Animal::getId, Function.identity()));
  }

  @Transactional(readOnly = true)
  public AnimalDetailsResponse findPublicById(Long id) {
    return animalRepository
        .findById(id)
        .filter(animal -> animal.getStatus() != AnimalStatus.DRAFT)
        .map(
            animal ->
                animalMapper.toDetails(
                    animal,
                    photoService.urlsOf(animal.getId()),
                    (int)
                        applicationRepository.countByAnimalIdAndStatusIn(
                            animal.getId(), ApplicationStatus.IN_QUEUE)))
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.NOT_FOUND, "ANIMAL_NOT_FOUND", "Животното не е намерено."));
  }
}
