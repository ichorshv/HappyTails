package com.happytails.adoption.service;

import com.happytails.adoption.exception.SocialPublishException;

/** Publishes a post on the shelter's Facebook page. */
public interface SocialPublisher {

  /**
   * Publishes the post and returns the id Facebook gave it.
   *
   * @throws SocialPublishException when Facebook is not reachable or refuses the post
   */
  String publish(SocialPostContent content);
}
