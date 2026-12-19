package com.happytails.adoption.service;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * Facebook stand-in that never calls the internet. Active when {@code social.provider} is "fake"
 * (the default), so tests and local runs do not post anything. It only logs the posts and keeps
 * them in memory, so tests can check what would have been posted or changed.
 */
@Service
@ConditionalOnProperty(name = "social.provider", havingValue = "fake", matchIfMissing = true)
public class FakeSocialPublisher implements SocialPublisher {

  private static final Logger log = LoggerFactory.getLogger(FakeSocialPublisher.class);

  /** A change of a post's text. */
  public record Update(String postId, String message) {}

  private final AtomicLong nextId = new AtomicLong(1);
  private final List<SocialPostContent> published = new CopyOnWriteArrayList<>();
  private final List<Update> updates = new CopyOnWriteArrayList<>();
  private final List<String> deleted = new CopyOnWriteArrayList<>();

  @Override
  public String publish(SocialPostContent content) {
    String postId = "fake-" + nextId.getAndIncrement();
    published.add(content);
    log.info(
        "Fake Facebook post {} ({}): {}",
        postId,
        content.hasPhoto() ? "with photo" : "no photo",
        content.link());
    return postId;
  }

  @Override
  public void update(String postId, String message) {
    updates.add(new Update(postId, message));
    log.info("Fake Facebook post {} changed: {}", postId, message.lines().findFirst().orElse(""));
  }

  @Override
  public void delete(String postId) {
    deleted.add(postId);
    log.info("Fake Facebook post {} deleted", postId);
  }

  /** The posts published so far, oldest first. */
  public List<SocialPostContent> published() {
    return List.copyOf(published);
  }

  /** The changes of posts so far, oldest first. */
  public List<Update> updates() {
    return List.copyOf(updates);
  }

  /** The ids of the deleted posts, oldest first. */
  public List<String> deleted() {
    return List.copyOf(deleted);
  }
}
