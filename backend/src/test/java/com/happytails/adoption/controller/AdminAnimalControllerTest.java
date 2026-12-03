package com.happytails.adoption.controller;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.happytails.adoption.enums.AnimalStatus;
import com.happytails.adoption.service.AnimalStatusChanged;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@RecordApplicationEvents
@WithMockUser(roles = "STAFF")
class AdminAnimalControllerTest {

  private static final String REX =
      """
      {
        "name": "  Рекс  ",
        "species": "DOG",
        "ageMonths": 24,
        "size": "MEDIUM",
        "description": "Спокойно и дружелюбно куче.",
        "vaccinated": true,
        "neutered": false,
        "medicalNotes": "  ",
        "requirements": ["YARD", "NO_CATS"]
      }
      """;

  @Autowired private MockMvc mockMvc;
  @Autowired private ApplicationEvents events;

  @Test
  void listsAnimalsWithEveryStatus() throws Exception {
    mockMvc
        .perform(get("/api/admin/animals"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[?(@.id == 9)].status").value("DRAFT"))
        .andExpect(jsonPath("$.content[?(@.id == 10)].status").value("ADOPTED"));
  }

  @Test
  void filtersTheListByStatus() throws Exception {
    mockMvc
        .perform(get("/api/admin/animals").param("status", "DRAFT"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[*].status", everyItem(equalTo("DRAFT"))))
        .andExpect(jsonPath("$.content[?(@.id == 9)].name").value("Мишо"));
  }

  @Test
  void rejectsUnknownStatusAndNegativePage() throws Exception {
    mockMvc
        .perform(get("/api/admin/animals").param("status", "LOST"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    mockMvc
        .perform(get("/api/admin/animals").param("page", "-1"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  void showsDraftToStaff() throws Exception {
    mockMvc
        .perform(get("/api/admin/animals/9"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Мишо"))
        .andExpect(jsonPath("$.status").value("DRAFT"));
    mockMvc
        .perform(get("/api/admin/animals/999999"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("ANIMAL_NOT_FOUND"));
  }

  @Test
  void createsDraftThatIsNotInTheCatalog() throws Exception {
    String body =
        mockMvc
            .perform(json(post("/api/admin/animals"), REX))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("Рекс"))
            .andExpect(jsonPath("$.status").value("DRAFT"))
            .andExpect(jsonPath("$.neutered").value(false))
            .andExpect(jsonPath("$.medicalNotes").doesNotExist())
            .andExpect(jsonPath("$.requirements.length()").value(2))
            .andReturn()
            .getResponse()
            .getContentAsString();
    Integer id = JsonPath.read(body, "$.id");

    mockMvc.perform(get("/api/animals/" + id)).andExpect(status().isNotFound());
  }

  @Test
  void rejectsInvalidAnimalWithTheFields() throws Exception {
    mockMvc
        .perform(
            json(
                post("/api/admin/animals"),
                "{\"name\": \"\", \"species\": \"DOG\", \"ageMonths\": -1}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
        .andExpect(jsonPath("$.details[?(@ =~ /^name:.*/)]").exists())
        .andExpect(jsonPath("$.details[?(@ =~ /^ageMonths:.*/)]").exists())
        .andExpect(jsonPath("$.details[?(@ =~ /^size:.*/)]").exists())
        .andExpect(jsonPath("$.details[?(@ =~ /^vaccinated:.*/)]").exists());
  }

  @Test
  void updatesAllFieldsButNotTheStatus() throws Exception {
    mockMvc
        .perform(json(put("/api/admin/animals/1"), REX))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Рекс"))
        .andExpect(jsonPath("$.ageMonths").value(24))
        .andExpect(jsonPath("$.requirements.length()").value(2))
        .andExpect(jsonPath("$.status").value("AVAILABLE"));

    mockMvc
        .perform(get("/api/animals/1"))
        .andExpect(jsonPath("$.name").value("Рекс"))
        .andExpect(jsonPath("$.requirements[0]").value("YARD"))
        .andExpect(jsonPath("$.requirements[1]").value("NO_CATS"));
  }

  @Test
  void updateOfUnknownAnimalReturns404() throws Exception {
    mockMvc
        .perform(json(put("/api/admin/animals/999999"), REX))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("ANIMAL_NOT_FOUND"));
  }

  @Test
  void publishesDraftToTheCatalog() throws Exception {
    mockMvc
        .perform(post("/api/admin/animals/9/publish").with(csrf()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("AVAILABLE"));

    mockMvc
        .perform(get("/api/animals/9"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Мишо"));
    assertEquals(
        1,
        events.stream(AnimalStatusChanged.class)
            .filter(e -> e.newStatus() == AnimalStatus.AVAILABLE)
            .count());
  }

  @Test
  void publishingAnAnimalThatIsNotADraftReturns409() throws Exception {
    mockMvc
        .perform(post("/api/admin/animals/1/publish").with(csrf()))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("ANIMAL_NOT_DRAFT"));
  }

  @Test
  @WithMockUser(roles = "APPLICANT")
  void applicantCannotCreateAnimals() throws Exception {
    mockMvc.perform(json(post("/api/admin/animals"), REX)).andExpect(status().isForbidden());
  }

  private static MockHttpServletRequestBuilder json(
      MockHttpServletRequestBuilder request, String body) {
    return request.with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body);
  }
}
