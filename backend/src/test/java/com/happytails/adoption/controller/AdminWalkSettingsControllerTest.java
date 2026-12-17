package com.happytails.adoption.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/** Settings of the walks (docs/api/walks.md, section 6). Every test is rolled back at the end. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminWalkSettingsControllerTest {

  private static final String URL = "/api/admin/walk-settings";

  private static final String VALID =
      """
            {"workStart": "10:00", "workEnd": "16:30", "slotMinutes": 30, "staffCount": 3}
            """;

  @Autowired private MockMvc mockMvc;

  private ResultActions putSettings(String body) throws Exception {
    return mockMvc.perform(
        put(URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body));
  }

  @Test
  @DisplayName("Without login the settings return 401")
  void anonymousGets401() throws Exception {
    mockMvc
        .perform(get(URL))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    putSettings(VALID).andExpect(status().isUnauthorized());
  }

  @Test
  @WithMockUser(roles = "STAFF")
  @DisplayName("Staff cannot read or change the settings: 403")
  void staffGets403() throws Exception {
    mockMvc
        .perform(get(URL))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    putSettings(VALID).andExpect(status().isForbidden());
  }

  @Test
  @WithMockUser(roles = "APPLICANT")
  @DisplayName("An applicant cannot read or change the settings: 403")
  void applicantGets403() throws Exception {
    mockMvc.perform(get(URL)).andExpect(status().isForbidden());
    putSettings(VALID).andExpect(status().isForbidden());
  }

  @Test
  @WithMockUser(roles = "ADMIN")
  @DisplayName("The admin reads the settings")
  void adminReadsTheSettings() throws Exception {
    mockMvc
        .perform(get(URL))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.workStart").isString())
        .andExpect(jsonPath("$.workEnd").isString())
        .andExpect(jsonPath("$.slotMinutes").isNumber())
        .andExpect(jsonPath("$.staffCount").isNumber());
  }

  @Test
  @WithMockUser(roles = "ADMIN")
  @DisplayName("The admin saves new settings and reads them back")
  void adminSavesTheSettings() throws Exception {
    putSettings(VALID)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.workStart").value("10:00"))
        .andExpect(jsonPath("$.workEnd").value("16:30"))
        .andExpect(jsonPath("$.slotMinutes").value(30))
        .andExpect(jsonPath("$.staffCount").value(3));

    mockMvc
        .perform(get(URL))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.workStart").value("10:00"))
        .andExpect(jsonPath("$.workEnd").value("16:30"))
        .andExpect(jsonPath("$.slotMinutes").value(30))
        .andExpect(jsonPath("$.staffCount").value(3));
  }

  @Test
  @WithMockUser(roles = "ADMIN")
  @DisplayName("Invalid values are rejected with 400 VALIDATION_ERROR")
  void invalidValuesAreRejected() throws Exception {
    // The start is after the end.
    putSettings(
            """
                {"workStart": "17:00", "workEnd": "09:00", "slotMinutes": 60, "staffCount": 2}
                """)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    // The start equals the end.
    putSettings(
            """
                {"workStart": "09:00", "workEnd": "09:00", "slotMinutes": 60, "staffCount": 2}
                """)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    // The length of a walk is zero.
    putSettings(
            """
                {"workStart": "09:00", "workEnd": "17:00", "slotMinutes": 0, "staffCount": 2}
                """)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    // The number of walks at the same time is negative.
    putSettings(
            """
                {"workStart": "09:00", "workEnd": "17:00", "slotMinutes": 60, "staffCount": -1}
                """)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    // A time that is not HH:mm.
    putSettings(
            """
                {"workStart": "25:00", "workEnd": "17:00", "slotMinutes": 60, "staffCount": 2}
                """)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    // A missing field.
    putSettings(
            """
                {"workStart": "09:00", "workEnd": "17:00", "slotMinutes": 60}
                """)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  @WithMockUser(roles = "ADMIN")
  @DisplayName("Rejected values do not change the saved settings")
  void rejectedValuesChangeNothing() throws Exception {
    putSettings(VALID).andExpect(status().isOk());

    putSettings(
            """
                {"workStart": "17:00", "workEnd": "09:00", "slotMinutes": 15, "staffCount": 9}
                """)
        .andExpect(status().isBadRequest());

    mockMvc
        .perform(get(URL))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.workStart").value("10:00"))
        .andExpect(jsonPath("$.slotMinutes").value(30))
        .andExpect(jsonPath("$.staffCount").value(3));
  }
}
