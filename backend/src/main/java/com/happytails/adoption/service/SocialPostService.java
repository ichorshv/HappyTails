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
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Publishes the Facebook post of an animal that is ready for adoption and keeps its id. */
@Service
public class SocialPostService {

  private static final Logger log = LoggerFactory.getLogger(SocialPostService.class);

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
   * Posts the animal on Facebook, once. Nothing happens when it already has a post (e.g. it is
   * available again after a failed adoption) or is no longer available. Runs in its own
   * transaction, because it is called after the status change is already saved.
   *
   * @throws com.happytails.adoption.exception.SocialPublishException when Facebook fails
   */
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void publishAvailable(Long animalId) {
    if (socialPostRepository.existsByAnimalId(animalId)) {
      return;
    }
    Animal animal = animalRepository.findById(animalId).orElse(null);
    if (animal == null || animal.getStatus() != AnimalStatus.AVAILABLE) {
      return;
    }
    String postId = publisher.publish(contentOf(animal));
    socialPostRepository.save(new SocialPost(animalId, postId, Instant.now(clock)));
  }

  SocialPostContent contentOf(Animal animal) {
    String link = siteUrl + "/animals/" + animal.getId();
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
