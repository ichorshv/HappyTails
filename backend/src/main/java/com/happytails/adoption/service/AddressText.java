package com.happytails.adoption.service;

import java.util.regex.Pattern;

/** Builds the text that is sent to the geocoding service for an applicant's address. */
final class AddressText {

  /** "ул." in front of the street: the geocoder finds the street only without it. */
  private static final Pattern STREET_PREFIX =
      Pattern.compile("^\\s*ул\\.?\\s+", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

  private AddressText() {}

  /**
   * The shelter works in Bulgaria, so the country is added to avoid matches abroad.
   *
   * @param street street and number
   * @param city city or village
   * @return text for the geocoding search
   */
  static String of(String street, String city) {
    String cleanStreet = STREET_PREFIX.matcher(street).replaceFirst("");
    return cleanStreet + ", " + city + ", България";
  }
}
