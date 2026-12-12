package com.happytails.adoption.service;

/**
 * What is posted on Facebook for one animal.
 *
 * @param message the text of the post
 * @param link the animal's page in the catalog
 * @param photo the main photo, or null when the animal has none
 * @param photoContentType e.g. "image/jpeg", or null without a photo
 */
public record SocialPostContent(
    String message, String link, byte[] photo, String photoContentType) {

  public boolean hasPhoto() {
    return photo != null;
  }
}
