package com.happytails.adoption.repository;

import com.happytails.adoption.entity.SocialPost;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SocialPostRepository extends JpaRepository<SocialPost, Long> {

  boolean existsByAnimalId(Long animalId);

  Optional<SocialPost> findByAnimalId(Long animalId);

  /** Posts whose next attempt after an error is due. */
  List<SocialPost> findTop20ByNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(Instant now);
}
