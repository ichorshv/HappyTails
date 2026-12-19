package com.happytails.adoption.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.Application;
import com.happytails.adoption.enums.AnimalSize;
import com.happytails.adoption.enums.AnimalStatus;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.enums.Species;
import com.happytails.adoption.repository.AnimalPhotoRepository;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.ApplicationRepository;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "animals.photos.dir=target/test-photos")
@AutoConfigureMockMvc
@Transactional
@WithMockUser(roles = "STAFF")
class AdminAnimalDeleteTest {

  private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1, 2, 3};

  @Autowired private MockMvc mockMvc;
  @Autowired private AnimalRepository animalRepository;
  @Autowired private AnimalPhotoRepository photoRepository;
  @Autowired private ApplicationRepository applicationRepository;

  private Long animal(AnimalStatus status) {
    Animal animal =
        new Animal(
            "Delete Test Dog",
            Species.DOG,
            24,
            AnimalSize.MEDIUM,
            "Animal for the delete test",
            true,
            true,
            null,
            Set.of(),
            Instant.now());
    animal.changeStatus(status);
    return animalRepository.saveAndFlush(animal).getId();
  }

  private void application(Long animalId, Long applicantId, ApplicationStatus status) {
    Application application =
        new Application(applicantId, animalId, "Test Street", "Sofia", "Sofia", Instant.now());
    application.setStatus(status);
    applicationRepository.saveAndFlush(application);
  }

  @Test
  void deletesADraftTogetherWithItsPhotos() throws Exception {
    Long id = animal(AnimalStatus.DRAFT);
    mockMvc
        .perform(
            multipart("/api/admin/animals/" + id + "/photos")
                .file(new MockMultipartFile("files", "a.jpg", "image/jpeg", JPEG))
                .file(new MockMultipartFile("files", "b.jpg", "image/jpeg", JPEG))
                .with(csrf()))
        .andExpect(status().isCreated());
    assertEquals(2, photoRepository.findByAnimal_IdOrderBySortOrderAscIdAsc(id).size());

    mockMvc
        .perform(delete("/api/admin/animals/" + id).with(csrf()))
        .andExpect(status().isNoContent());

    assertTrue(animalRepository.findById(id).isEmpty());
    assertTrue(photoRepository.findByAnimal_IdOrderBySortOrderAscIdAsc(id).isEmpty());
    mockMvc.perform(get("/api/admin/animals/" + id)).andExpect(status().isNotFound());
  }

  @Test
  void aDraftWithApplicationsCannotBeDeleted() throws Exception {
    Long id = animal(AnimalStatus.DRAFT);
    application(id, 401L, ApplicationStatus.REJECTED);

    mockMvc
        .perform(delete("/api/admin/animals/" + id).with(csrf()))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("ANIMAL_HAS_APPLICATIONS"));

    assertTrue(animalRepository.findById(id).isPresent());
  }

  @Test
  void onlyADraftCanBeDeleted() throws Exception {
    for (AnimalStatus status :
        new AnimalStatus[] {AnimalStatus.AVAILABLE, AnimalStatus.RESERVED, AnimalStatus.ADOPTED}) {
      Long id = animal(status);
      mockMvc
          .perform(delete("/api/admin/animals/" + id).with(csrf()))
          .andExpect(status().isConflict())
          .andExpect(jsonPath("$.code").value("ANIMAL_NOT_DRAFT"));
      assertTrue(animalRepository.findById(id).isPresent());
    }
  }

  @Test
  void unknownAnimalReturns404() throws Exception {
    mockMvc
        .perform(delete("/api/admin/animals/999999").with(csrf()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("ANIMAL_NOT_FOUND"));
  }

  @Test
  @WithMockUser(roles = "APPLICANT")
  void applicantCannotDeleteAnimals() throws Exception {
    mockMvc.perform(delete("/api/admin/animals/9").with(csrf())).andExpect(status().isForbidden());
  }

  @Test
  void anonymousIsRejected() throws Exception {
    mockMvc
        .perform(delete("/api/admin/animals/9").with(anonymous()).with(csrf()))
        .andExpect(status().isUnauthorized());
  }
}
