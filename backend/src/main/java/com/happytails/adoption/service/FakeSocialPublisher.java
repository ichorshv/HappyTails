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
 * (the default), so tests and local runs do not post anything. It only logs the post and keeps it
 * in memory, so tests can check what would have been posted.
 */
@Service
@ConditionalOnProperty(name = "social.provider", havingValue = "fake", matchIfMissing = true)
public class FakeSocialPublisher implements SocialPublisher {

  private static final Logger log = LoggerFactory.getLogger(FakeSocialPublisher.class);

  private final AtomicLong nextId = new AtomicLong(1);
  private final List<SocialPostContent> published = new CopyOnWriteArrayList<>();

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

  /** The posts published so far, oldest first. */
  public List<SocialPostContent> published() {
    return List.copyOf(published);
  }
}
