package com.happytails.adoption.service;

import com.happytails.adoption.entity.SocialPost;
import com.happytails.adoption.repository.SocialPostRepository;
import java.time.Clock;
import java.time.Instant;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Every minute tries again the Facebook posts that failed and whose next attempt is due. */
@Component
public class SocialPostRetryJob {

  private final SocialPostRepository socialPostRepository;
  private final SocialPostService socialPostService;
  private final Clock clock;

  public SocialPostRetryJob(
      SocialPostRepository socialPostRepository, SocialPostService socialPostService, Clock clock) {
    this.socialPostRepository = socialPostRepository;
    this.socialPostService = socialPostService;
    this.clock = clock;
  }

  @Scheduled(initialDelay = 60_000, fixedDelay = 60_000)
  public void run() {
    retryDue(Instant.now(clock));
  }

  /** Each post is tried in its own transaction, so one failure does not stop the others. */
  public void retryDue(Instant now) {
    for (SocialPost post :
        socialPostRepository.findTop20ByNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(now)) {
      socialPostService.sync(post.getAnimalId());
    }
  }
}
