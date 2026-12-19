package com.happytails.adoption.service;

import com.happytails.adoption.exception.SocialPublishException;

/** Publishes and changes posts on the shelter's Facebook page. */
public interface SocialPublisher {

  /**
   * Publishes the post and returns the id Facebook gave it.
   *
   * @throws SocialPublishException when Facebook is not reachable or refuses the post
   */
  String publish(SocialPostContent content);

  /**
   * Replaces the text of a published post, e.g. when the animal finds a home.
   *
   * @throws SocialPublishException when Facebook is not reachable or refuses the change
   */
  void update(String postId, String message);

  /**
   * Deletes a published post, e.g. when the animal is hidden from the catalog again.
   *
   * @throws SocialPublishException when Facebook is not reachable or refuses the deletion
   */
  void delete(String postId);
}
