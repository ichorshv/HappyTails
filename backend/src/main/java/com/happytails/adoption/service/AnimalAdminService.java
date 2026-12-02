package com.happytails.adoption.service;

import com.happytails.adoption.dto.AdminAnimalSummaryResponse;
import com.happytails.adoption.dto.AnimalDetailsResponse;
import com.happytails.adoption.dto.AnimalRequest;
import com.happytails.adoption.dto.PageResponse;
import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.enums.AnimalStatus;
import com.happytails.adoption.enums.RequirementType;
import com.happytails.adoption.exception.ApiException;
import com.happytails.adoption.mapper.AnimalMapper;
import com.happytails.adoption.repository.AnimalRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Staff work with animals: list with every status, create, edit and publish. */
@Service
public class AnimalAdminService {

  static final int PAGE_SIZE = 12;

  private static final Sort NEWEST_FIRST =
      Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

  private final AnimalRepository animalRepository;
  private final AnimalMapper animalMapper;
  private final AnimalPhotoService photoService;
  private final AnimalStatusService statusService;
  private final Clock clock;

  public AnimalAdminService(
      AnimalRepository animalRepository,
      AnimalMapper animalMapper,
      AnimalPhotoService photoService,
      AnimalStatusService statusService,
      Clock clock) {
    this.animalRepository = animalRepository;
    this.animalMapper = animalMapper;
    this.photoService = photoService;
    this.statusService = statusService;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public PageResponse<AdminAnimalSummaryResponse> findAll(AnimalStatus status, int page) {
    Page<Animal> animals =
        animalRepository.findAllForStaff(status, PageRequest.of(page, PAGE_SIZE, NEWEST_FIRST));

    Map<Long, String> mainPhotos =
        photoService.mainPhotoUrls(animals.getContent().stream().map(Animal::getId).toList());

    return new PageResponse<>(
        animals.getContent().stream()
            .map(animal -> animalMapper.toAdminSummary(animal, mainPhotos.get(animal.getId())))
            .toList(),
        animals.getNumber(),
        animals.getTotalElements(),
        animals.getTotalPages());
  }

  /** Unlike the public details, drafts are returned too (for the edit form). */
  @Transactional(readOnly = true)
  public AnimalDetailsResponse findById(Long id) {
    return toDetails(getAnimal(id));
  }

  /** A new animal is always a draft and is not shown in the catalog. */
  @Transactional
  public AnimalDetailsResponse create(AnimalRequest request) {
    Animal animal =
        new Animal(
            request.name().trim(),
            request.species(),
            request.ageMonths(),
            request.size(),
            request.description().trim(),
            request.vaccinated(),
            request.neutered(),
            notesOf(request),
            requirementsOf(request),
            Instant.now(clock));
    return toDetails(animalRepository.save(animal));
  }

  @Transactional
  public AnimalDetailsResponse update(Long id, AnimalRequest request) {
    Animal animal = getAnimal(id);
    animal.update(
        request.name().trim(),
        request.species(),
        request.ageMonths(),
        request.size(),
        request.description().trim(),
        request.vaccinated(),
        request.neutered(),
        notesOf(request),
        requirementsOf(request));
    return toDetails(animal);
  }

  /**
   * DRAFT → AVAILABLE through AnimalStatusService, which publishes AnimalStatusChanged (the
   * Facebook post listens for it).
   */
  @Transactional
  public AnimalDetailsResponse publish(Long id) {
    Animal animal = getAnimal(id);
    if (animal.getStatus() != AnimalStatus.DRAFT) {
      throw new ApiException(
          HttpStatus.CONFLICT, "ANIMAL_NOT_DRAFT", "Публикува се само животно в чернова.");
    }
    statusService.publish(id);
    return toDetails(animal);
  }

  private Animal getAnimal(Long id) {
    return animalRepository
        .findById(id)
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.NOT_FOUND, "ANIMAL_NOT_FOUND", "Животното не е намерено."));
  }

  private AnimalDetailsResponse toDetails(Animal animal) {
    return animalMapper.toDetails(animal, photoService.urlsOf(animal.getId()));
  }

  /** Empty notes are saved as "no notes". */
  private static String notesOf(AnimalRequest request) {
    String notes = request.medicalNotes();
    return notes == null || notes.isBlank() ? null : notes.trim();
  }

  private static Set<RequirementType> requirementsOf(AnimalRequest request) {
    return request.requirements() == null ? Set.of() : request.requirements();
  }
}
