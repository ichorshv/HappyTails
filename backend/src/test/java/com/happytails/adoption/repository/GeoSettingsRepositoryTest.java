package com.happytails.adoption.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.happytails.adoption.entity.GeoSettings;
import jakarta.persistence.EntityManager;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class GeoSettingsRepositoryTest {

    @Autowired private GeoSettingsRepository repository;
    @Autowired private EntityManager entityManager;

    @Test
    @DisplayName("The settings row is created by the migration")
    void settingsRowExists() {
        assertThat(repository.findById(1L)).isPresent();
    }

    @Test
    @DisplayName("Changed settings and the list of municipalities are saved")
    void savesChanges() {
        GeoSettings settings = repository.findById(1L).orElseThrow();
        settings.setMaxDistanceKm(75);
        settings.setAllowedMunicipalities(Set.of("Пловдив"));
        repository.saveAndFlush(settings);
        entityManager.clear();

        GeoSettings reloaded = repository.findById(1L).orElseThrow();
        assertThat(reloaded.getMaxDistanceKm()).isEqualTo(75);
        assertThat(reloaded.getAllowedMunicipalities()).containsExactly("Пловдив");
    }
}