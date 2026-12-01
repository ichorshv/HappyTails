package com.happytails.adoption.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "animals.photos.dir=target/test-photos")
@AutoConfigureMockMvc
@Transactional
@WithMockUser(roles = "STAFF")
class AnimalPhotoControllerTest {

  private static final byte[] PNG = {
    (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3, 4
  };
  private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1, 2, 3};

  @Autowired private MockMvc mockMvc;

  @Test
  void uploadsPhotoAndServesItPublicly() throws Exception {
    String body =
        mockMvc
            .perform(upload(1, file("rex.png", PNG)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$[0].url").exists())
            .andReturn()
            .getResponse()
            .getContentAsString();
    String url = JsonPath.read(body, "$[0].url");

    mockMvc
        .perform(get(url).with(anonymous()))
        .andExpect(status().isOk())
        .andExpect(content().contentType("image/png"))
        .andExpect(content().bytes(PNG));
  }

  @Test
  void photosAppearInDetailsAndTheFirstOneInTheCatalog() throws Exception {
    mockMvc
        .perform(upload(1, file("a.jpg", JPEG), file("b.png", PNG)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.length()").value(2));

    String details =
        mockMvc
            .perform(get("/api/animals/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.photos.length()").value(2))
            .andReturn()
            .getResponse()
            .getContentAsString();
    String firstPhoto = JsonPath.read(details, "$.photos[0]");

    mockMvc
        .perform(get("/api/animals").param("size", "LARGE").param("species", "DOG"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[?(@.id == 1)].photoUrl").value(firstPhoto));
  }

  @Test
  void rejectsFileThatIsNotAnImage() throws Exception {
    mockMvc
        .perform(upload(1, file("virus.png", "not an image".getBytes())))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("ANIMAL_PHOTO_INVALID_TYPE"));
  }

  @Test
  void rejectsPhotoLargerThan5Mb() throws Exception {
    byte[] big = Arrays.copyOf(JPEG, 5 * 1024 * 1024 + 1);
    mockMvc
        .perform(upload(1, file("big.jpg", big)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("ANIMAL_PHOTO_TOO_LARGE"));
  }

  @Test
  void rejectsMoreThanTenPhotos() throws Exception {
    MockMultipartFile[] eleven = new MockMultipartFile[11];
    for (int i = 0; i < eleven.length; i++) {
      eleven[i] = file("p" + i + ".png", PNG);
    }
    mockMvc
        .perform(upload(1, eleven))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("ANIMAL_PHOTO_LIMIT_REACHED"));
  }

  @Test
  void rejectsRequestWithoutFiles() throws Exception {
    mockMvc
        .perform(multipart("/api/admin/animals/1/photos").with(csrf()))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  void deletesPhoto() throws Exception {
    String body =
        mockMvc
            .perform(upload(1, file("rex.png", PNG)))
            .andReturn()
            .getResponse()
            .getContentAsString();
    String url = JsonPath.read(body, "$[0].url");
    Integer photoId = JsonPath.read(body, "$[0].id");

    mockMvc
        .perform(delete("/api/admin/animals/1/photos/" + photoId).with(csrf()))
        .andExpect(status().isNoContent());
    mockMvc
        .perform(get(url))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("ANIMAL_PHOTO_NOT_FOUND"));
  }

  @Test
  void uploadForUnknownAnimalReturns404() throws Exception {
    mockMvc
        .perform(upload(999999, file("rex.png", PNG)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("ANIMAL_NOT_FOUND"));
  }

  @Test
  @WithMockUser(roles = "APPLICANT")
  void applicantCannotUploadPhotos() throws Exception {
    mockMvc.perform(upload(1, file("rex.png", PNG))).andExpect(status().isForbidden());
  }

  private static MockMultipartFile file(String name, byte[] bytes) {
    return new MockMultipartFile("files", name, "application/octet-stream", bytes);
  }

  private static MockMultipartHttpServletRequestBuilder upload(
      long animalId, MockMultipartFile... files) {
    MockMultipartHttpServletRequestBuilder request =
        multipart("/api/admin/animals/" + animalId + "/photos");
    for (MockMultipartFile file : files) {
      request.file(file);
    }
    request.with(csrf());
    return request;
  }
}
