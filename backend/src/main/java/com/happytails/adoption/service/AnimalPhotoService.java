package com.happytails.adoption.service;

import com.happytails.adoption.dto.AnimalPhotoResponse;
import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.AnimalPhoto;
import com.happytails.adoption.enums.PhotoType;
import com.happytails.adoption.exception.ApiException;
import com.happytails.adoption.repository.AnimalPhotoRepository;
import com.happytails.adoption.repository.AnimalRepository;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AnimalPhotoService {
  static final long MAX_BYTES = 5L * 1024 * 1024;
  static final int MAX_PHOTOS_PER_ANIMAL = 10;

  private final AnimalRepository animalRepository;
  private final AnimalPhotoRepository photoRepository;
  private final AnimalPhotoStorage storage;
  private final Clock clock;

  public AnimalPhotoService(
      AnimalRepository animalRepository,
      AnimalPhotoRepository photoRepository,
      AnimalPhotoStorage storage,
      Clock clock) {
    this.animalRepository = animalRepository;
    this.photoRepository = photoRepository;
    this.storage = storage;
    this.clock = clock;
  }

  @Transactional
  public List<AnimalPhotoResponse> upload(Long animalId, List<MultipartFile> files) {
    Animal animal =
        animalRepository
            .findById(animalId)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.NOT_FOUND, "ANIMAL_NOT_FOUND", "Животното не е намерено."));
    if (files == null || files.isEmpty()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Изберете поне една снимка.");
    }

    int existing = photoRepository.countByAnimal_Id(animalId);
    if (existing + files.size() > MAX_PHOTOS_PER_ANIMAL) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          "ANIMAL_PHOTO_LIMIT_REACHED",
          "Едно животно може да има най-много " + MAX_PHOTOS_PER_ANIMAL + " снимки.");
    }

    List<byte[]> contents = new ArrayList<>();
    List<PhotoType> types = new ArrayList<>();
    for (MultipartFile file : files) {
      if (file.getSize() > MAX_BYTES) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "ANIMAL_PHOTO_TOO_LARGE",
            "Снимката „" + file.getOriginalFilename() + "“ е по-голяма от 5 MB.");
      }
      byte[] bytes = bytesOf(file);
      PhotoType type =
          PhotoType.detect(bytes)
              .orElseThrow(
                  () ->
                      new ApiException(
                          HttpStatus.BAD_REQUEST,
                          "ANIMAL_PHOTO_INVALID_TYPE",
                          "„"
                              + file.getOriginalFilename()
                              + "“ не е снимка във формат JPEG, PNG или WebP."));
      contents.add(bytes);
      types.add(type);
    }

    List<AnimalPhotoResponse> saved = new ArrayList<>();
    for (int i = 0; i < contents.size(); i++) {
      PhotoType type = types.get(i);
      String fileName = storage.save(contents.get(i), type.getExtension());
      AnimalPhoto photo =
          photoRepository.save(
              new AnimalPhoto(
                  animal, fileName, type.getContentType(), existing + i, Instant.now(clock)));
      saved.add(new AnimalPhotoResponse(photo.getId(), urlOf(animalId, photo.getId())));
    }
    return saved;
  }

  @Transactional
  public void delete(Long animalId, Long photoId) {
    AnimalPhoto photo = getPhoto(animalId, photoId);
    photoRepository.delete(photo);
    storage.delete(photo.getFileName());
  }

  @Transactional
  public void deleteAllOf(Long animalId) {
    List<AnimalPhoto> photos = photoRepository.findByAnimal_IdOrderBySortOrderAscIdAsc(animalId);
    photoRepository.deleteAll(photos);
    photoRepository.flush();
    photos.forEach(photo -> storage.delete(photo.getFileName()));
  }

  @Transactional(readOnly = true)
  public PhotoFile read(Long animalId, Long photoId) {
    AnimalPhoto photo = getPhoto(animalId, photoId);
    return new PhotoFile(storage.read(photo.getFileName()), photo.getContentType());
  }

  @Transactional(readOnly = true)
  public List<String> urlsOf(Long animalId) {
    return photoRepository.findByAnimal_IdOrderBySortOrderAscIdAsc(animalId).stream()
        .map(photo -> urlOf(animalId, photo.getId()))
        .toList();
  }

  @Transactional(readOnly = true)
  public Map<Long, String> mainPhotoUrls(Collection<Long> animalIds) {
    Map<Long, String> result = new LinkedHashMap<>();
    if (animalIds.isEmpty()) {
      return result;
    }
    for (AnimalPhoto photo : photoRepository.findByAnimal_IdInOrderBySortOrderAscIdAsc(animalIds)) {
      result.putIfAbsent(photo.getAnimalId(), urlOf(photo.getAnimalId(), photo.getId()));
    }
    return result;
  }

  private AnimalPhoto getPhoto(Long animalId, Long photoId) {
    return photoRepository
        .findByIdAndAnimal_Id(photoId, animalId)
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.NOT_FOUND, "ANIMAL_PHOTO_NOT_FOUND", "Снимката не е намерена."));
  }

  private static String urlOf(Long animalId, Long photoId) {
    return "/api/animals/" + animalId + "/photos/" + photoId;
  }

  private static byte[] bytesOf(MultipartFile file) {
    try {
      return file.getBytes();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  public record PhotoFile(byte[] bytes, String contentType) {}
}
