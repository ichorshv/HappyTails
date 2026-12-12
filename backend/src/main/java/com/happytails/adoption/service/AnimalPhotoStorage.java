package com.happytails.adoption.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class AnimalPhotoStorage {

  private final Path folder;

  public AnimalPhotoStorage(@Value("${animals.photos.dir}") String folder) {
    this.folder = Path.of(folder).toAbsolutePath().normalize();
  }

  public String save(byte[] bytes, String extension) {
    String fileName = UUID.randomUUID() + extension;
    try {
      Files.createDirectories(folder);
      Files.write(folder.resolve(fileName), bytes);
      return fileName;
    } catch (IOException e) {
      throw new UncheckedIOException("Could not save photo " + fileName, e);
    }
  }

  public byte[] read(String fileName) {
    try {
      return Files.readAllBytes(folder.resolve(fileName));
    } catch (IOException e) {
      throw new UncheckedIOException("Could not read photo " + fileName, e);
    }
  }

  public boolean exists(String fileName) {
    return Files.isRegularFile(folder.resolve(fileName));
  }

  public void delete(String fileName) {
    try {
      Files.deleteIfExists(folder.resolve(fileName));
    } catch (IOException e) {
      throw new UncheckedIOException("Could not delete photo " + fileName, e);
    }
  }
}
