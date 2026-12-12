package com.happytails.adoption.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class SocialPostServiceTest {

  private static final Instant NOW = Instant.parse("2026-12-08T10:00:00Z");
  private static final byte[] PHOTO = {1, 2, 3};

  private final AnimalRepository animalRepository = mock(AnimalRepository.class);
  private final AnimalPhotoRepository photoRepository = mock(AnimalPhotoRepository.class);
  private final AnimalPhotoStorage photoStorage = mock(AnimalPhotoStorage.class);
  private final SocialPostRepository socialPostRepository = mock(SocialPostRepository.class);
  private final SocialPublisher publisher = mock(SocialPublisher.class);
  private SocialPostService service;

  @BeforeEach
  void setUp() {
    service =
        new SocialPostService(
            animalRepository,
            photoRepository,
            photoStorage,
            socialPostRepository,
            publisher,
            Clock.fixed(NOW, ZoneOffset.UTC),
            "https://happytails.test/");
  }

  @Test
  void postsAvailableAnimalWithItsMainPhotoAndKeepsThePostId() {
    Animal mira = animal(AnimalStatus.AVAILABLE);
    List<AnimalPhoto> photos = List.of(photo("main.jpg"), photo("second.jpg"));
    when(photoRepository.findByAnimal_IdOrderBySortOrderAscIdAsc(1L)).thenReturn(photos);
    when(photoStorage.read("main.jpg")).thenReturn(PHOTO);
    when(publisher.publish(any())).thenReturn("123_456");

    service.publishAvailable(mira.getId());

    ArgumentCaptor<SocialPostContent> content = ArgumentCaptor.forClass(SocialPostContent.class);
    verify(publisher).publish(content.capture());
    assertThat(content.getValue().message())
        .startsWith("Мира търси дом!")
        .contains("Голяма и добра.")
        .contains("Вид: куче")
        .contains("Възраст: 2 години и 1 месец")
        .contains("Размер: голям")
        .endsWith("https://happytails.test/animals/1");
    assertThat(content.getValue().link()).isEqualTo("https://happytails.test/animals/1");
    assertThat(content.getValue().photo()).isEqualTo(PHOTO);
    assertThat(content.getValue().photoContentType()).isEqualTo("image/jpeg");

    ArgumentCaptor<SocialPost> saved = ArgumentCaptor.forClass(SocialPost.class);
    verify(socialPostRepository).save(saved.capture());
    assertThat(saved.getValue().getAnimalId()).isEqualTo(1L);
    assertThat(saved.getValue().getPostId()).isEqualTo("123_456");
    assertThat(saved.getValue().getCreatedAt()).isEqualTo(NOW);
  }

  @Test
  void postsWithoutPhotoWhenTheAnimalHasNone() {
    animal(AnimalStatus.AVAILABLE);
    when(photoRepository.findByAnimal_IdOrderBySortOrderAscIdAsc(1L)).thenReturn(List.of());
    when(publisher.publish(any())).thenReturn("123_456");

    service.publishAvailable(1L);

    ArgumentCaptor<SocialPostContent> content = ArgumentCaptor.forClass(SocialPostContent.class);
    verify(publisher).publish(content.capture());
    assertThat(content.getValue().hasPhoto()).isFalse();
  }

  @Test
  void postsWithoutPhotoWhenThePhotoFileCannotBeRead() {
    animal(AnimalStatus.AVAILABLE);
    List<AnimalPhoto> photos = List.of(photo("lost.jpg"));
    when(photoRepository.findByAnimal_IdOrderBySortOrderAscIdAsc(1L)).thenReturn(photos);
    when(photoStorage.read("lost.jpg")).thenThrow(new IllegalStateException("no file"));
    when(publisher.publish(any())).thenReturn("123_456");

    service.publishAvailable(1L);

    ArgumentCaptor<SocialPostContent> content = ArgumentCaptor.forClass(SocialPostContent.class);
    verify(publisher).publish(content.capture());
    assertThat(content.getValue().hasPhoto()).isFalse();
  }

  @Test
  void doesNotPostTwiceWhenTheAnimalIsAvailableAgain() {
    animal(AnimalStatus.AVAILABLE);
    when(socialPostRepository.existsByAnimalId(1L)).thenReturn(true);

    service.publishAvailable(1L);

    verify(publisher, never()).publish(any());
    verify(socialPostRepository, never()).save(any());
  }

  @Test
  void doesNotPostAnAnimalThatIsNoLongerAvailable() {
    animal(AnimalStatus.RESERVED);

    service.publishAvailable(1L);

    verify(publisher, never()).publish(any());
  }

  @Test
  void formatsTheAgeAsInTheCatalog() {
    assertThat(SocialPostService.formatAge(1)).isEqualTo("1 месец");
    assertThat(SocialPostService.formatAge(4)).isEqualTo("4 месеца");
    assertThat(SocialPostService.formatAge(12)).isEqualTo("1 година");
    assertThat(SocialPostService.formatAge(36)).isEqualTo("3 години");
    assertThat(SocialPostService.formatAge(25)).isEqualTo("2 години и 1 месец");
  }

  private Animal animal(AnimalStatus status) {
    Animal animal = mock(Animal.class);
    when(animal.getId()).thenReturn(1L);
    when(animal.getName()).thenReturn("Мира");
    when(animal.getDescription()).thenReturn("Голяма и добра.");
    when(animal.getSpecies()).thenReturn(Species.DOG);
    when(animal.getAgeMonths()).thenReturn(25);
    when(animal.getSize()).thenReturn(AnimalSize.LARGE);
    when(animal.getStatus()).thenReturn(status);
    when(animalRepository.findById(1L)).thenReturn(Optional.of(animal));
    return animal;
  }

  private static AnimalPhoto photo(String fileName) {
    AnimalPhoto photo = mock(AnimalPhoto.class);
    when(photo.getFileName()).thenReturn(fileName);
    when(photo.getContentType()).thenReturn("image/jpeg");
    return photo;
  }
}
