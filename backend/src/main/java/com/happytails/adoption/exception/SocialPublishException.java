package com.happytails.adoption.exception;

/** Facebook could not be reached or refused the post. */
public class SocialPublishException extends RuntimeException {

  public SocialPublishException(String message, Throwable cause) {
    super(message, cause);
  }

  public SocialPublishException(String message) {
    super(message);
  }
}
