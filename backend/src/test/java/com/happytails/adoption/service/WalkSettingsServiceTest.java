package com.happytails.adoption.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.happytails.adoption.dto.WalkSettingsDto;
import com.happytails.adoption.entity.WalkSettings;
import com.happytails.adoption.exception.ApiException;
import com.happytails.adoption.repository.WalkSettingsRepository;
import java.time.LocalTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class WalkSettingsServiceTest {

  private final WalkSettingsRepository repository = mock(WalkSettingsRepository.class);
  private final WalkSettingsService service = new WalkSettingsService(repository);

  private WalkSettings current() {
    return new WalkSettings(1L, LocalTime.of(9, 0), LocalTime.of(17, 0), 60, 2);
  }

  @Test
  void getReturnsTimesAsHoursAndMinutes() {
    when(repository.findById(1L)).thenReturn(Optional.of(current()));

    WalkSettingsDto result = service.get();

    assertEquals("09:00", result.workStart());
    assertEquals("17:00", result.workEnd());
    assertEquals(60, result.slotMinutes());
    assertEquals(2, result.staffCount());
  }

  @Test
  void updateSavesNewValues() {
    WalkSettings settings = current();
    when(repository.findForUpdate()).thenReturn(Optional.of(settings));
    when(repository.save(any(WalkSettings.class))).thenAnswer(call -> call.getArgument(0));

    WalkSettingsDto result = service.update(new WalkSettingsDto("10:00", "16:30", 30, 3));

    assertEquals(LocalTime.of(10, 0), settings.getWorkStart());
    assertEquals(LocalTime.of(16, 30), settings.getWorkEnd());
    assertEquals(30, settings.getSlotMinutes());
    assertEquals(3, settings.getStaffCount());
    assertEquals("16:30", result.workEnd());
  }

  @Test
  void startNotBeforeEndIsRejectedAndNothingIsSaved() {
    assertThrows(
        ApiException.class, () -> service.update(new WalkSettingsDto("17:00", "09:00", 60, 2)));
    assertThrows(
        ApiException.class, () -> service.update(new WalkSettingsDto("09:00", "09:00", 60, 2)));

    verify(repository, never()).save(any(WalkSettings.class));
  }
}
