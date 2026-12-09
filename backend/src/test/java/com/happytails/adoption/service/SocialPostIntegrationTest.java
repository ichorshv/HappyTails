package com.happytails.adoption.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.happytails.adoption.entity.SocialPost;
import com.happytails.adoption.enums.AnimalStatus;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.SocialPostRepository;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Publishing a draft posts it on Facebook (the fake publisher). Not @Transactional: the post is
 * made only after the status change is committed, so the test puts the seed data back itself.
 */
@SpringBootTest
class SocialPostIntegrationTest {

  private static final long MISHO_DRAFT = 9L;

  @Autowired private AnimalStatusService animalStatusService;
  @Autowired private AnimalRepository animalRepository;
  @Autowired private SocialPostRepository socialPostRepository;
  @Autowired private FakeSocialPublisher publisher;
  @Autowired private JdbcTemplate jdbcTemplate;

  @AfterEach
  void restoreSeedData() {
    jdbcTemplate.update("DELETE FROM social_post WHERE animal_id = ?", MISHO_DRAFT);
    jdbcTemplate.update("UPDATE animals SET status = 'DRAFT' WHERE id = ?", MISHO_DRAFT);
  }

  @Test
  void publishingADraftPostsItOnceAndKeepsThePostId() {
    int before = publisher.published().size();

    animalStatusService.publish(MISHO_DRAFT);

    SocialPost post = socialPostRepository.findByAnimalId(MISHO_DRAFT).orElseThrow();
    assertThat(post.getPostId()).startsWith("fake-");
    List<SocialPostContent> published = publisher.published();
    assertThat(published).hasSize(before + 1);
    assertThat(published.getLast().message()).startsWith("Мишо търси дом!");
    assertThat(published.getLast().link()).endsWith("/animals/" + MISHO_DRAFT);
    assertThat(animalRepository.findById(MISHO_DRAFT).orElseThrow().getStatus())
        .isEqualTo(AnimalStatus.AVAILABLE);
  }

  @Test
  void otherStatusChangesDoNotPost() {
    animalStatusService.publish(MISHO_DRAFT);
    int after = publisher.published().size();

    animalStatusService.markReserved(MISHO_DRAFT);
    animalStatusService.markAvailable(MISHO_DRAFT);

    // Reserved does not post, and available again keeps the first post
    assertThat(publisher.published()).hasSize(after);
    assertThat(socialPostRepository.findAll())
        .filteredOn(post -> post.getAnimalId() == MISHO_DRAFT)
        .hasSize(1);
  }
}
