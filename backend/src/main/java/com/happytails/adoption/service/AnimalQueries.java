package com.happytails.adoption.service;

import com.happytails.adoption.exception.ApiException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;

/** What the animal services share: the catalog page and the error for a missing animal. */
final class AnimalQueries {
  /** Animals on one page of the public catalog and of the staff list. */
  static final int PAGE_SIZE = 12;

  /** Newest animals first; the id breaks ties between animals added at the same moment. */
  static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

  private AnimalQueries() {}

  /** The 404 for an animal that does not exist (or that the caller may not see). */
  static ApiException animalNotFound() {
    return new ApiException(HttpStatus.NOT_FOUND, "ANIMAL_NOT_FOUND", "Животното не е намерено.");
  }
}
