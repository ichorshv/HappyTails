package com.happytails.adoption.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AnimalDetailsControllerTest {

  @Autowired private MockMvc mockMvc;

  @Test
  void showsAllDetailsOfAvailableAnimalWithoutLogin() throws Exception {
    mockMvc
        .perform(get("/api/animals/1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.name").value("Мира"))
        .andExpect(jsonPath("$.species").value("DOG"))
        .andExpect(jsonPath("$.description").exists())
        .andExpect(jsonPath("$.vaccinated").value(true))
        .andExpect(jsonPath("$.status").value("AVAILABLE"))
        .andExpect(jsonPath("$.requirements.length()").value(5))
        .andExpect(jsonPath("$.requirements[0]").value("YARD"))
        .andExpect(jsonPath("$.photos").isArray());
  }

  @Test
  void showsMedicalNotes() throws Exception {
    mockMvc
        .perform(get("/api/animals/5"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.medicalNotes").exists())
        .andExpect(jsonPath("$.requirements").isEmpty());
  }

  @Test
  void reservedAndAdoptedAnimalsStayVisible() throws Exception {
    mockMvc
        .perform(get("/api/animals/7"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("RESERVED"));
    mockMvc
        .perform(get("/api/animals/10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("ADOPTED"));
  }

  @Test
  void draftIsNotPublic() throws Exception {
    mockMvc
        .perform(get("/api/animals/9"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("ANIMAL_NOT_FOUND"));
  }

  @Test
  void unknownAnimalReturns404() throws Exception {
    mockMvc
        .perform(get("/api/animals/999999"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("ANIMAL_NOT_FOUND"));
  }

  @Test
  void idThatIsNotANumberReturns400() throws Exception {
    mockMvc
        .perform(get("/api/animals/abc"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }
}
