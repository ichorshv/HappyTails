package com.happytails.adoption.service;

import com.happytails.adoption.dto.AdminAnimalSummaryResponse;
import com.happytails.adoption.dto.AnimalDetailsResponse;
import com.happytails.adoption.dto.AnimalRequest;
import com.happytails.adoption.dto.PageResponse;
import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.enums.AnimalStatus;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.enums.RequirementType;
import com.happytails.adoption.exception.ApiException;
import com.happytails.adoption.mapper.AnimalMapper;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.ApplicationRepository;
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

@Service
public class AnimalAdminService {
  static final int PAGE_SIZE = 12;

  private static final Sort NEWEST_FIRST =
      Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

  private final AnimalRepository animalRepository;
  private final AnimalMapper animalMapper;
  private final AnimalPhotoService photoService;
  private final AnimalStatusService statusService;
  private final ApplicationRepository applicationRepository;
  private final Clock clock;

  public AnimalAdminService(
      AnimalRepository animalRepository,
      AnimalMapper animalMapper,
      AnimalPhotoService photoService,
      AnimalStatusService statusService,
      ApplicationRepository applicationRepository,
      Clock clock) {
    this.animalRepository = animalRepository;
    this.animalMapper = animalMapper;
    this.photoService = photoService;
    this.statusService = statusService;
    this.applicationRepository = applicationRepository;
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

  @Transactional(readOnly = true)
  public AnimalDetailsResponse findById(Long id) {
    return toDetails(getAnimal(id));
  }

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
    animal.setSex(request.sex());
    return toDetails(animalRepository.save(animal));
  }

  @Transactional
  public AnimalDetailsResponse update(Long id, AnimalRequest request) {
    Animal animal = getAnimal(id);
    animal.update(
        request.name().trim(),
        request.species(),
        request.sex(),
        request.ageMonths(),
        request.size(),
        request.description().trim(),
        request.vaccinated(),
        request.neutered(),
        notesOf(request),
        requirementsOf(request));
    return toDetails(animal);
  }

  @Transactional
  public void delete(Long id) {
    Animal animal = getAnimal(id);
    if (animal.getStatus() != AnimalStatus.DRAFT) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "ANIMAL_NOT_DRAFT",
          "Изтрива се само чернова. Първо скрийте животното от каталога.");
    }
    if (applicationRepository.existsByAnimalId(id)) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "ANIMAL_HAS_APPLICATIONS",
          "За животното има заявления и не може да се изтрие. Скрийте го от каталога.");
    }
    photoService.deleteAllOf(id);
    animalRepository.delete(animal);
    animalRepository.flush();
  }

  @Transactional
  public AnimalDetailsResponse unpublish(Long id) {
    Animal animal = getAnimal(id);
    if (animal.getStatus() != AnimalStatus.AVAILABLE) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "ANIMAL_NOT_AVAILABLE",
          "Скрива се само животно, което е в каталога.");
    }
    if (applicationRepository.countByAnimalIdAndStatusIn(id, ApplicationStatus.ACTIVE) > 0) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "ANIMAL_HAS_ACTIVE_APPLICATIONS",
          "Животното има заявления в ход. Приключете ги, преди да го скриете от каталога.");
    }
    statusService.unpublish(id);
    return toDetails(animal);
  }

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
    int queueSize =
        (int)
            applicationRepository.countByAnimalIdAndStatusIn(
                animal.getId(), ApplicationStatus.IN_QUEUE);
    return animalMapper.toDetails(animal, photoService.urlsOf(animal.getId()), queueSize);
  }

  private static String notesOf(AnimalRequest request) {
    String notes = request.medicalNotes();
    return notes == null || notes.isBlank() ? null : notes.trim();
  }

  private static Set<RequirementType> requirementsOf(AnimalRequest request) {
    return request.requirements() == null ? Set.of() : request.requirements();
  }
}
