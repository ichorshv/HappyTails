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
 * Publishing a draft posts it on Facebook (the fake publisher); later status changes change the
 * post. Not @Transactional: the post is made only after the status change is committed, so the test
 * puts the seed data back itself.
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
  void reservedAndAdoptedChangeThePostInsteadOfPostingAgain() {
    animalStatusService.publish(MISHO_DRAFT);
    String postId = socialPostRepository.findByAnimalId(MISHO_DRAFT).orElseThrow().getPostId();
    int published = publisher.published().size();
    int updates = publisher.updates().size();

    animalStatusService.markReserved(MISHO_DRAFT);
    animalStatusService.markAdopted(MISHO_DRAFT);

    assertThat(publisher.published()).hasSize(published);
    List<FakeSocialPublisher.Update> changes = publisher.updates();
    assertThat(changes).hasSize(updates + 2);
    assertThat(changes.get(updates).postId()).isEqualTo(postId);
    assertThat(changes.get(updates).message()).startsWith("🧡 Резервирано: Мишо");
    assertThat(changes.get(updates + 1).message()).startsWith("🏡 Мишо намери дом!");
    SocialPost post = socialPostRepository.findByAnimalId(MISHO_DRAFT).orElseThrow();
    assertThat(post.getPostedStatus()).isEqualTo(AnimalStatus.ADOPTED);
    assertThat(post.getNextAttemptAt()).isNull();
  }

  @Test
  void hidingDeletesThePostAndPublishingAgainMakesANewOne() {
    animalStatusService.publish(MISHO_DRAFT);
    String firstPostId = socialPostRepository.findByAnimalId(MISHO_DRAFT).orElseThrow().getPostId();

    animalStatusService.unpublish(MISHO_DRAFT);

    assertThat(publisher.deleted()).contains(firstPostId);
    assertThat(socialPostRepository.findByAnimalId(MISHO_DRAFT)).isEmpty();

    animalStatusService.publish(MISHO_DRAFT);

    String secondPostId =
        socialPostRepository.findByAnimalId(MISHO_DRAFT).orElseThrow().getPostId();
    assertThat(secondPostId).startsWith("fake-").isNotEqualTo(firstPostId);
  }
}
