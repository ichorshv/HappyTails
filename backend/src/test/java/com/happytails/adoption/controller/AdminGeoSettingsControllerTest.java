package com.happytails.adoption.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItems;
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

/** Settings of the distance rule (docs/api/applications.md, section 3). */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminGeoSettingsControllerTest {

    private static final String URL = "/api/admin/geo-settings";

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
    }

    @Test
    @WithMockUser(roles = "STAFF")
    @DisplayName("Staff cannot read or change the settings: 403")
    void staffGets403() throws Exception {
        mockMvc
                .perform(get(URL))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        putSettings(
                """
                {"shelterLat": 42.7, "shelterLon": 23.3, "maxDistanceKm": 30,
                 "allowedMunicipalities": []}
                """)
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "APPLICANT")
    @DisplayName("An applicant cannot read or change the settings: 403")
    void applicantGets403() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isForbidden());
        putSettings(
                """
                {"shelterLat": 42.7, "shelterLon": 23.3, "maxDistanceKm": 30,
                 "allowedMunicipalities": []}
                """)
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("The admin reads the starting settings")
    void adminReadsTheSettings() throws Exception {
        mockMvc
                .perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shelterLat").isNumber())
                .andExpect(jsonPath("$.shelterLon").isNumber())
                .andExpect(jsonPath("$.maxDistanceKm").isNumber())
                .andExpect(jsonPath("$.allowedMunicipalities", hasItems("Божурище", "Столична")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("The admin saves new settings and reads them back")
    void adminSavesTheSettings() throws Exception {
        putSettings(
                """
                {"shelterLat": 42.1354, "shelterLon": 24.7453, "maxDistanceKm": 80,
                 "allowedMunicipalities": [" Пловдив ", "Марица", "Пловдив"]}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shelterLat").value(42.1354))
                .andExpect(jsonPath("$.shelterLon").value(24.7453))
                .andExpect(jsonPath("$.maxDistanceKm").value(80.0))
                .andExpect(jsonPath("$.allowedMunicipalities", contains("Марица", "Пловдив")));

        mockMvc
                .perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shelterLat").value(42.1354))
                .andExpect(jsonPath("$.maxDistanceKm").value(80.0))
                .andExpect(jsonPath("$.allowedMunicipalities", contains("Марица", "Пловдив")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("The admin can leave the list of municipalities empty")
    void emptyListIsAllowed() throws Exception {
        putSettings(
                """
                {"shelterLat": 42.7, "shelterLon": 23.3, "maxDistanceKm": 30,
                 "allowedMunicipalities": []}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allowedMunicipalities").isEmpty());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Invalid values are rejected with 400 VALIDATION_ERROR")
    void invalidValuesAreRejected() throws Exception {
        // A negative distance.
        putSettings(
                """
                {"shelterLat": 42.7, "shelterLon": 23.3, "maxDistanceKm": -5,
                 "allowedMunicipalities": []}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        // Zero distance.
        putSettings(
                """
                {"shelterLat": 42.7, "shelterLon": 23.3, "maxDistanceKm": 0,
                 "allowedMunicipalities": []}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        // Latitude and longitude out of range.
        putSettings(
                """
                {"shelterLat": 91, "shelterLon": 23.3, "maxDistanceKm": 30,
                 "allowedMunicipalities": []}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        putSettings(
                """
                {"shelterLat": 42.7, "shelterLon": 181, "maxDistanceKm": 30,
                 "allowedMunicipalities": []}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        // A blank municipality name.
        putSettings(
                """
                {"shelterLat": 42.7, "shelterLon": 23.3, "maxDistanceKm": 30,
                 "allowedMunicipalities": ["Столична", "  "]}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        // A missing field.
        putSettings(
                """
                {"shelterLat": 42.7, "shelterLon": 23.3, "allowedMunicipalities": []}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Rejected values do not change the saved settings")
    void rejectedValuesChangeNothing() throws Exception {
        putSettings(
                """
                {"shelterLat": 42.7, "shelterLon": 23.3, "maxDistanceKm": -5,
                 "allowedMunicipalities": ["Пловдив"]}
                """)
                .andExpect(status().isBadRequest());

        mockMvc
                .perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allowedMunicipalities", hasItems("Божурище", "Столична")));
    }
}