package com.happytails.adoption.demo;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DemoDataLoaderTest {

  @Test
  @DisplayName("The demo walk is on the next day when that day is a weekday")
  void nextWorkingDayFromMonday() {
    assertThat(DemoDataLoader.nextWorkingDay(LocalDate.of(2026, 12, 14)))
        .isEqualTo(LocalDate.of(2026, 12, 15));
  }

  @Test
  @DisplayName("The demo walk skips Saturday and Sunday when the data is loaded on Friday")
  void nextWorkingDayFromFriday() {
    assertThat(DemoDataLoader.nextWorkingDay(LocalDate.of(2026, 12, 11)))
        .isEqualTo(LocalDate.of(2026, 12, 14));
  }

  @Test
  @DisplayName("The demo walk is on Monday when the data is loaded on Saturday")
  void nextWorkingDayFromSaturday() {
    assertThat(DemoDataLoader.nextWorkingDay(LocalDate.of(2026, 12, 12)))
        .isEqualTo(LocalDate.of(2026, 12, 14));
  }
}
