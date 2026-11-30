package com.happytails.adoption.controller;

import com.happytails.adoption.service.AnimalPhotoService;
import com.happytails.adoption.service.AnimalPhotoService.PhotoFile;
import java.time.Duration;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/animals/{animalId}/photos")
public class AnimalPhotoController {

  private final AnimalPhotoService photoService;

  public AnimalPhotoController(AnimalPhotoService photoService) {
    this.photoService = photoService;
  }

  @GetMapping("/{photoId}")
  public ResponseEntity<byte[]> getPhoto(@PathVariable Long animalId, @PathVariable Long photoId) {
    PhotoFile photo = photoService.read(animalId, photoId);
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(photo.contentType()))
        .cacheControl(CacheControl.maxAge(Duration.ofDays(1)))
        .body(photo.bytes());
  }
}
