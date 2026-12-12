package com.happytails.adoption.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.happytails.adoption.enums.AnimalStatus;
import com.happytails.adoption.exception.SocialPublishException;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.SocialPostRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** A Facebook error is only logged: the animal is still published and no post id is saved. */
@SpringBootTest
class SocialPostFailureTest {

  private static final long MISHO_DRAFT = 9L;

  @Autowired private AnimalStatusService animalStatusService;
  @Autowired private AnimalRepository animalRepository;
  @Autowired private SocialPostRepository socialPostRepository;
  @Autowired private JdbcTemplate jdbcTemplate;

  @MockitoBean private SocialPublisher publisher;

  @AfterEach
  void restoreSeedData() {
    jdbcTemplate.update("DELETE FROM social_post WHERE animal_id = ?", MISHO_DRAFT);
    jdbcTemplate.update("UPDATE animals SET status = 'DRAFT' WHERE id = ?", MISHO_DRAFT);
  }

  @Test
  void facebookErrorDoesNotStopThePublishing() {
    when(publisher.publish(any())).thenThrow(new SocialPublishException("Facebook is down"));

    animalStatusService.publish(MISHO_DRAFT);

    verify(publisher).publish(any());
    assertThat(animalRepository.findById(MISHO_DRAFT).orElseThrow().getStatus())
        .isEqualTo(AnimalStatus.AVAILABLE);
    assertThat(socialPostRepository.existsByAnimalId(MISHO_DRAFT)).isFalse();
  }
}
