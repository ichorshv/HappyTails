package com.happytails.adoption.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.AnimalPhoto;
import com.happytails.adoption.entity.SocialPost;
import com.happytails.adoption.enums.AnimalSize;
import com.happytails.adoption.enums.AnimalStatus;
import com.happytails.adoption.enums.Species;
import com.happytails.adoption.exception.SocialPublishException;
import com.happytails.adoption.repository.AnimalPhotoRepository;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.SocialPostRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class SocialPostServiceTest {

  private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");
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
    when(socialPostRepository.save(any())).then(returnsFirstArg());
  }

  // Publishing (#45)

  @Test
  void postsAvailableAnimalWithItsMainPhotoAndKeepsThePostId() {
    animal(AnimalStatus.AVAILABLE);
    List<AnimalPhoto> photos = List.of(photo("main.jpg"), photo("second.jpg"));
    when(photoRepository.findByAnimal_IdOrderBySortOrderAscIdAsc(1L)).thenReturn(photos);
    when(photoStorage.read("main.jpg")).thenReturn(PHOTO);
    when(publisher.publish(any())).thenReturn("123_456");

    service.sync(1L);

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

    SocialPost saved = savedPost();
    assertThat(saved.getAnimalId()).isEqualTo(1L);
    assertThat(saved.getPostId()).isEqualTo("123_456");
    assertThat(saved.getPostedStatus()).isEqualTo(AnimalStatus.AVAILABLE);
    assertThat(saved.getNextAttemptAt()).isNull();
    assertThat(saved.getCreatedAt()).isEqualTo(NOW);
  }

  @Test
  void postsWithoutPhotoWhenTheAnimalHasNone() {
    animal(AnimalStatus.AVAILABLE);
    when(photoRepository.findByAnimal_IdOrderBySortOrderAscIdAsc(1L)).thenReturn(List.of());
    when(publisher.publish(any())).thenReturn("123_456");

    service.sync(1L);

    assertThat(publishedContent().hasPhoto()).isFalse();
  }

  @Test
  void postsWithoutPhotoWhenThePhotoFileCannotBeRead() {
    animal(AnimalStatus.AVAILABLE);
    List<AnimalPhoto> photos = List.of(photo("lost.jpg"));
    when(photoRepository.findByAnimal_IdOrderBySortOrderAscIdAsc(1L)).thenReturn(photos);
    when(photoStorage.read("lost.jpg")).thenThrow(new IllegalStateException("no file"));
    when(publisher.publish(any())).thenReturn("123_456");

    service.sync(1L);

    assertThat(publishedContent().hasPhoto()).isFalse();
  }

  @Test
  void doesNothingWhenThePostAlreadyShowsTheStatus() {
    animal(AnimalStatus.AVAILABLE);
    existingPost("123_456", AnimalStatus.AVAILABLE);

    service.sync(1L);

    verify(publisher, never()).publish(any());
    verify(publisher, never()).update(anyString(), anyString());
  }

  @Test
  void anAnimalThatWasNeverPostedGetsNoPostWhenReserved() {
    animal(AnimalStatus.RESERVED);

    service.sync(1L);

    verify(publisher, never()).publish(any());
    verify(socialPostRepository, never()).save(any());
  }

  // Changing the post (#57)

  @Test
  void reservedChangesThePostText() {
    animal(AnimalStatus.RESERVED);
    SocialPost post = existingPost("123_456", AnimalStatus.AVAILABLE);

    service.sync(1L);

    verify(publisher)
        .update(
            "123_456",
            "🧡 Резервирано: Мира вече има одобрен кандидат за осиновяване. Благодарим на всички,"
                + " които споделиха!\n\nhttps://happytails.test/animals/1");
    assertThat(post.getPostedStatus()).isEqualTo(AnimalStatus.RESERVED);
  }

  @Test
  void adoptedSaysTheAnimalFoundAHome() {
    animal(AnimalStatus.ADOPTED);
    SocialPost post = existingPost("123_456", AnimalStatus.RESERVED);

    service.sync(1L);

    ArgumentCaptor<String> message = ArgumentCaptor.forClass(String.class);
    verify(publisher).update(eq("123_456"), message.capture());
    assertThat(message.getValue())
        .startsWith("🏡 Мира намери дом!")
        .endsWith("https://happytails.test/animals");
    assertThat(post.getPostedStatus()).isEqualTo(AnimalStatus.ADOPTED);
  }

  @Test
  void availableAgainGetsTheFirstTextBack() {
    animal(AnimalStatus.AVAILABLE);
    when(photoRepository.findByAnimal_IdOrderBySortOrderAscIdAsc(1L)).thenReturn(List.of());
    existingPost("123_456", AnimalStatus.RESERVED);

    service.sync(1L);

    ArgumentCaptor<String> message = ArgumentCaptor.forClass(String.class);
    verify(publisher).update(eq("123_456"), message.capture());
    assertThat(message.getValue()).startsWith("Мира търси дом!");
    verify(publisher, never()).publish(any());
  }

  // Errors and retries (#57)

  @Test
  void aFailedPostIsSavedWithTheNextAttempt() {
    animal(AnimalStatus.AVAILABLE);
    when(publisher.publish(any())).thenThrow(new SocialPublishException("Facebook is down"));

    service.sync(1L);

    SocialPost saved = savedPost();
    assertThat(saved.getPostId()).isNull();
    assertThat(saved.getAttempts()).isEqualTo(1);
    assertThat(saved.getLastError()).isEqualTo("Facebook is down");
    assertThat(saved.getNextAttemptAt()).isEqualTo(NOW.plus(Duration.ofMinutes(1)));
  }

  @Test
  void eachRetryWaitsTwiceAsLong() {
    animal(AnimalStatus.RESERVED);
    SocialPost post = existingPost("123_456", AnimalStatus.AVAILABLE);
    doThrow(new SocialPublishException("Facebook is down")).when(publisher).update(any(), any());

    service.sync(1L);
    service.sync(1L);

    assertThat(post.getAttempts()).isEqualTo(2);
    assertThat(post.getNextAttemptAt()).isEqualTo(NOW.plus(Duration.ofMinutes(2)));
    assertThat(post.getPostedStatus()).isEqualTo(AnimalStatus.AVAILABLE);
  }

  @Test
  void givesUpAfterTheLastAttempt() {
    animal(AnimalStatus.RESERVED);
    SocialPost post = existingPost("123_456", AnimalStatus.AVAILABLE);
    doThrow(new SocialPublishException("Facebook is down")).when(publisher).update(any(), any());

    for (int i = 0; i < SocialPostService.MAX_ATTEMPTS; i++) {
      service.sync(1L);
    }

    assertThat(post.getAttempts()).isEqualTo(SocialPostService.MAX_ATTEMPTS);
    assertThat(post.getNextAttemptAt()).isNull();
    assertThat(post.getLastError()).isEqualTo("Facebook is down");
  }

  @Test
  void aSuccessAfterAnErrorClearsTheError() {
    animal(AnimalStatus.AVAILABLE);
    when(publisher.publish(any()))
        .thenThrow(new SocialPublishException("Facebook is down"))
        .thenReturn("123_456");
    service.sync(1L);
    SocialPost post = savedPost();
    when(socialPostRepository.findByAnimalId(1L)).thenReturn(Optional.of(post));

    service.sync(1L);

    assertThat(post.getPostId()).isEqualTo("123_456");
    assertThat(post.getAttempts()).isZero();
    assertThat(post.getLastError()).isNull();
    assertThat(post.getNextAttemptAt()).isNull();
  }

  @Test
  void stopsRetryingWhenTheAnimalIsReservedBeforeItsFirstPost() {
    animal(AnimalStatus.RESERVED);
    SocialPost post = new SocialPost(1L, NOW);
    post.markFailed("Facebook is down", NOW, false);
    when(socialPostRepository.findByAnimalId(1L)).thenReturn(Optional.of(post));

    service.sync(1L);

    verify(publisher, never()).publish(any());
    assertThat(post.getNextAttemptAt()).isNull();
  }

  // Hiding from the catalog (#197)

  @Test
  void hidingTheAnimalDeletesThePostAndForgetsIt() {
    animal(AnimalStatus.DRAFT);
    SocialPost post = existingPost("PAGE_222", AnimalStatus.AVAILABLE);

    service.sync(1L);

    verify(publisher).delete("PAGE_222");
    verify(socialPostRepository).delete(post);
  }

  @Test
  void aPostThatNeverGotThroughIsOnlyForgottenWhenTheAnimalIsHidden() {
    animal(AnimalStatus.DRAFT);
    SocialPost post = new SocialPost(1L, NOW);
    post.markFailed("Facebook is down", NOW, false);
    when(socialPostRepository.findByAnimalId(1L)).thenReturn(Optional.of(post));

    service.sync(1L);

    verify(publisher, never()).delete(any());
    verify(socialPostRepository).delete(post);
  }

  @Test
  void aFailedDeletionIsRetriedLater() {
    animal(AnimalStatus.DRAFT);
    SocialPost post = existingPost("PAGE_222", AnimalStatus.AVAILABLE);
    doThrow(new SocialPublishException("Facebook is down")).when(publisher).delete("PAGE_222");

    service.sync(1L);

    verify(socialPostRepository, never()).delete(any());
    assertThat(post.getAttempts()).isEqualTo(1);
    assertThat(post.getNextAttemptAt()).isEqualTo(NOW.plus(Duration.ofMinutes(1)));
  }

  @Test
  void aDraftThatWasNeverPostedNeedsNothing() {
    animal(AnimalStatus.DRAFT);

    service.sync(1L);

    verifyNoInteractions(publisher);
    verify(socialPostRepository, never()).delete(any());
  }

  @Test
  void formatsTheAgeAsInTheCatalog() {
    assertThat(SocialPostService.formatAge(1)).isEqualTo("1 месец");
    assertThat(SocialPostService.formatAge(4)).isEqualTo("4 месеца");
    assertThat(SocialPostService.formatAge(12)).isEqualTo("1 година");
    assertThat(SocialPostService.formatAge(36)).isEqualTo("3 години");
    assertThat(SocialPostService.formatAge(25)).isEqualTo("2 години и 1 месец");
  }

  private void animal(AnimalStatus status) {
    Animal animal = mock(Animal.class);
    when(animal.getId()).thenReturn(1L);
    when(animal.getName()).thenReturn("Мира");
    when(animal.getDescription()).thenReturn("Голяма и добра.");
    when(animal.getSpecies()).thenReturn(Species.DOG);
    when(animal.getAgeMonths()).thenReturn(25);
    when(animal.getSize()).thenReturn(AnimalSize.LARGE);
    when(animal.getStatus()).thenReturn(status);
    when(animalRepository.findById(1L)).thenReturn(Optional.of(animal));
  }

  private SocialPost existingPost(String postId, AnimalStatus shown) {
    SocialPost post = new SocialPost(1L, NOW);
    post.markPublished(postId, shown);
    when(socialPostRepository.findByAnimalId(1L)).thenReturn(Optional.of(post));
    return post;
  }

  private SocialPost savedPost() {
    ArgumentCaptor<SocialPost> saved = ArgumentCaptor.forClass(SocialPost.class);
    verify(socialPostRepository).save(saved.capture());
    return saved.getValue();
  }

  private SocialPostContent publishedContent() {
    ArgumentCaptor<SocialPostContent> content = ArgumentCaptor.forClass(SocialPostContent.class);
    verify(publisher).publish(content.capture());
    return content.getValue();
  }

  private static AnimalPhoto photo(String fileName) {
    AnimalPhoto photo = mock(AnimalPhoto.class);
    when(photo.getFileName()).thenReturn(fileName);
    when(photo.getContentType()).thenReturn("image/jpeg");
    return photo;
  }
}
