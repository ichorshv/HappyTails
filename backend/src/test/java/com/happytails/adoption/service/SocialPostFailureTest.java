package com.happytails.adoption.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.happytails.adoption.entity.SocialPost;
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

/** A Facebook error does not stop the publishing: the post is saved for a later attempt. */
@SpringBootTest
class SocialPostFailureTest {

  private static final long MISHO_DRAFT = 9L;

  @Autowired private AnimalStatusService animalStatusService;
  @Autowired private AnimalRepository animalRepository;
  @Autowired private SocialPostRepository socialPostRepository;
  @Autowired private SocialPostRetryJob retryJob;
  @Autowired private JdbcTemplate jdbcTemplate;

  @MockitoBean private SocialPublisher publisher;

  @AfterEach
  void restoreSeedData() {
    jdbcTemplate.update("DELETE FROM social_post WHERE animal_id = ?", MISHO_DRAFT);
    jdbcTemplate.update("UPDATE animals SET status = 'DRAFT' WHERE id = ?", MISHO_DRAFT);
  }

  @Test
  void facebookErrorDoesNotStopThePublishingAndThePostIsRetried() {
    when(publisher.publish(any()))
        .thenThrow(new SocialPublishException("Facebook is down"))
        .thenReturn("PAGE_123");

    animalStatusService.publish(MISHO_DRAFT);

    assertThat(animalRepository.findById(MISHO_DRAFT).orElseThrow().getStatus())
        .isEqualTo(AnimalStatus.AVAILABLE);
    SocialPost failed = socialPostRepository.findByAnimalId(MISHO_DRAFT).orElseThrow();
    assertThat(failed.getPostId()).isNull();
    assertThat(failed.getAttempts()).isEqualTo(1);
    assertThat(failed.getLastError()).isEqualTo("Facebook is down");
    assertThat(failed.getNextAttemptAt()).isNotNull();

    // Before the time of the next attempt nothing happens, after it the post goes through
    retryJob.retryDue(failed.getNextAttemptAt().minusSeconds(1));
    verify(publisher, times(1)).publish(any());
    retryJob.retryDue(failed.getNextAttemptAt());

    verify(publisher, times(2)).publish(any());
    SocialPost posted = socialPostRepository.findByAnimalId(MISHO_DRAFT).orElseThrow();
    assertThat(posted.getPostId()).isEqualTo("PAGE_123");
    assertThat(posted.getAttempts()).isZero();
    assertThat(posted.getNextAttemptAt()).isNull();
  }
}
