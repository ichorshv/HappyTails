package com.happytails.adoption.repository;

import com.happytails.adoption.entity.SocialPost;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SocialPostRepository extends JpaRepository<SocialPost, Long> {

  boolean existsByAnimalId(Long animalId);

  Optional<SocialPost> findByAnimalId(Long animalId);
}
