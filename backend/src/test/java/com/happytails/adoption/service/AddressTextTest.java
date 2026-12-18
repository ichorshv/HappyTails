package com.happytails.adoption.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AddressTextTest {

  @Test
  void addsCityAndCountry() {
    assertEquals("Витоша 10, София, България", AddressText.of("Витоша 10", "София"));
  }

  @Test
  void removesLeadingStreetAbbreviation() {
    assertEquals(
        "Княз Александър I 15, Пловдив, България",
        AddressText.of("ул. Княз Александър I 15", "Пловдив"));
  }

  @Test
  void removesAbbreviationWithoutDotOrInUpperCase() {
    assertEquals("Витоша 10, София, България", AddressText.of("Ул Витоша 10", "София"));
  }

  @Test
  void keepsStreetNamesThatOnlyStartWithTheSameLetters() {
    assertEquals(
        "Улица Васил Левски 5, София, България", AddressText.of("Улица Васил Левски 5", "София"));
  }
}
