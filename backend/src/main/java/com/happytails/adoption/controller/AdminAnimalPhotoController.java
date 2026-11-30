package com.happytails.adoption.controller;

import com.happytails.adoption.dto.AnimalPhotoResponse;
import com.happytails.adoption.service.AnimalPhotoService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin/animals/{animalId}/photos")
public class AdminAnimalPhotoController {

  private final AnimalPhotoService photoService;

  public AdminAnimalPhotoController(AnimalPhotoService photoService) {
    this.photoService = photoService;
  }

  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  public List<AnimalPhotoResponse> upload(
      @PathVariable Long animalId,
      @RequestParam(name = "files", required = false) List<MultipartFile> files) {
    return photoService.upload(animalId, files);
  }

  @DeleteMapping("/{photoId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable Long animalId, @PathVariable Long photoId) {
    photoService.delete(animalId, photoId);
  }
}
