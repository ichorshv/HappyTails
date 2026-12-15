package com.happytails.adoption.service;

import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.AnimalPhoto;
import com.happytails.adoption.entity.SocialPost;
import com.happytails.adoption.enums.AnimalSize;
import com.happytails.adoption.enums.AnimalStatus;
import com.happytails.adoption.enums.Species;
import com.happytails.adoption.repository.AnimalPhotoRepository;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.SocialPostRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * The Facebook post of an animal: published when it is ready for adoption, changed when it is
 * reserved or adopted, retried after an error from Facebook.
 */
@Service
public class SocialPostService {

  private static final Logger log = LoggerFactory.getLogger(SocialPostService.class);

  /** After this many failed attempts the post is given up; the error stays in last_error. */
  static final int MAX_ATTEMPTS = 5;

  /** The first retry is after 1 minute, then 2, 4 and 8 minutes. */
  static final Duration BASE_DELAY = Duration.ofMinutes(1);

  private static final int MAX_ERROR_LENGTH = 1000;

  private static final Map<Species, String> SPECIES =
      Map.of(Species.DOG, "куче", Species.CAT, "котка");
  private static final Map<AnimalSize, String> SIZE =
      Map.of(AnimalSize.SMALL, "малък", AnimalSize.MEDIUM, "среден", AnimalSize.LARGE, "голям");

  private final AnimalRepository animalRepository;
  private final AnimalPhotoRepository photoRepository;
  private final AnimalPhotoStorage photoStorage;
  private final SocialPostRepository socialPostRepository;
  private final SocialPublisher publisher;
  private final Clock clock;
  private final String siteUrl;

  public SocialPostService(
      AnimalRepository animalRepository,
      AnimalPhotoRepository photoRepository,
      AnimalPhotoStorage photoStorage,
      SocialPostRepository socialPostRepository,
      SocialPublisher publisher,
      Clock clock,
      @Value("${app.site-url:http://localhost}") String siteUrl) {
    this.animalRepository = animalRepository;
    this.photoRepository = photoRepository;
    this.photoStorage = photoStorage;
    this.socialPostRepository = socialPostRepository;
    this.publisher = publisher;
    this.clock = clock;
    this.siteUrl = siteUrl.endsWith("/") ? siteUrl.substring(0, siteUrl.length() - 1) : siteUrl;
  }

  /**
   * Brings the animal's Facebook post in line with its status: publishes it when the animal is
   * ready for adoption, changes its text when the animal is reserved, adopted or ready again. An
   * animal that was never posted gets no post when it is reserved or adopted. A Facebook error is
   * not thrown: it is saved with the time of the next attempt ({@link SocialPostRetryJob}). Runs in
   * its own transaction, because it is called after the status change is already saved.
   */
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void sync(Long animalId) {
    Instant now = Instant.now(clock);
    Animal animal = animalRepository.findById(animalId).orElse(null);
    if (animal == null || animal.getStatus() == AnimalStatus.DRAFT) {
      return;
    }
    AnimalStatus status = animal.getStatus();
    SocialPost post = socialPostRepository.findByAnimalId(animalId).orElse(null);
    if (post == null) {
      if (status != AnimalStatus.AVAILABLE) {
        return;
      }
      post = socialPostRepository.save(new SocialPost(animalId, now));
    }

    if (post.getPostId() == null && status != AnimalStatus.AVAILABLE) {
      // The first post never got through and the animal is no longer looking for a home
      post.stopRetrying();
      return;
    }
    if (post.getPostId() != null && post.getPostedStatus() == status) {
      post.stopRetrying();
      return;
    }

    try {
      if (post.getPostId() == null) {
        post.markPublished(publisher.publish(contentOf(animal)), status);
      } else {
        publisher.update(post.getPostId(), messageOf(animal));
        post.markShown(status);
      }
    } catch (RuntimeException ex) {
      boolean giveUp = post.getAttempts() + 1 >= MAX_ATTEMPTS;
      Instant nextAttempt = now.plus(BASE_DELAY.multipliedBy(1L << post.getAttempts()));
      post.markFailed(describe(ex), nextAttempt, giveUp);
      log.warn(
          "Facebook post for animal {} failed, attempt {}{}: {}",
          animalId,
          post.getAttempts(),
          giveUp ? ", giving up" : "",
          ex.getMessage());
    }
  }

  /** The text of the post for the animal's current status. */
  String messageOf(Animal animal) {
    return switch (animal.getStatus()) {
      case RESERVED ->
          "🧡 Резервирано: "
              + animal.getName()
              + " вече има одобрен кандидат за осиновяване. Благодарим на всички, които"
              + " споделиха!\n\n"
              + linkOf(animal);
      case ADOPTED ->
          "🏡 "
              + animal.getName()
              + " намери дом! Благодарим на всички, които споделиха и помогнаха.\n\n"
              + "Виж и животните, които още търсят дом: "
              + siteUrl
              + "/animals";
      default -> contentOf(animal).message();
    };
  }

  SocialPostContent contentOf(Animal animal) {
    String link = linkOf(animal);
    String message =
        animal.getName()
            + " търси дом! 🐾\n\n"
            + animal.getDescription()
            + "\n\nВид: "
            + SPECIES.get(animal.getSpecies())
            + "\nВъзраст: "
            + formatAge(animal.getAgeMonths())
            + "\nРазмер: "
            + SIZE.get(animal.getSize())
            + "\n\nВиж повече и кандидатствай за осиновяване: "
            + link;
    return mainPhoto(animal.getId())
        .map(photo -> new SocialPostContent(message, link, photo.bytes(), photo.contentType()))
        .orElse(new SocialPostContent(message, link, null, null));
  }

  private String linkOf(Animal animal) {
    return siteUrl + "/animals/" + animal.getId();
  }

  private static String describe(RuntimeException ex) {
    String message = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
    return message.length() > MAX_ERROR_LENGTH ? message.substring(0, MAX_ERROR_LENGTH) : message;
  }

  /** The first photo of the animal; without it the post is text with a link. */
  private Optional<Photo> mainPhoto(Long animalId) {
    Optional<AnimalPhoto> first =
        photoRepository.findByAnimal_IdOrderBySortOrderAscIdAsc(animalId).stream().findFirst();
    if (first.isEmpty()) {
      return Optional.empty();
    }
    try {
      return Optional.of(
          new Photo(photoStorage.read(first.get().getFileName()), first.get().getContentType()));
    } catch (RuntimeException ex) {
      log.warn("Photo of animal {} could not be read, posting without it", animalId, ex);
      return Optional.empty();
    }
  }

  /** 4 → "4 месеца", 25 → "2 години и 1 месец", as in the catalog. */
  static String formatAge(int ageMonths) {
    int years = ageMonths / 12;
    int months = ageMonths % 12;
    String yearsText = years + (years == 1 ? " година" : " години");
    String monthsText = months + (months == 1 ? " месец" : " месеца");
    if (years == 0) {
      return monthsText;
    }
    if (months == 0) {
      return yearsText;
    }
    return yearsText + " и " + monthsText;
  }

  private record Photo(byte[] bytes, String contentType) {}
}
