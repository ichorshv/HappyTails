package com.happytails.adoption.service;

import com.happytails.adoption.exception.SocialPublishException;
import java.util.Map;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Posts on the shelter's Facebook page through the Graph API. With a photo it uses {@code
 * /{page-id}/photos} (the photo with the text under it), without one {@code /{page-id}/feed} (the
 * text with the link). A change of the text goes to {@code /{post-id}}, a deletion is {@code DELETE
 * /{post-id}}. Created by {@link com.happytails.adoption.config.SocialConfig}.
 */
public class FacebookSocialPublisher implements SocialPublisher {

  private static final ParameterizedTypeReference<Map<String, Object>> JSON =
      new ParameterizedTypeReference<>() {};

  private final RestClient restClient;
  private final String pageId;
  private final String pageAccessToken;

  public FacebookSocialPublisher(RestClient restClient, String pageId, String pageAccessToken) {
    this.restClient = restClient;
    this.pageId = pageId;
    this.pageAccessToken = pageAccessToken;
  }

  @Override
  public String publish(SocialPostContent content) {
    MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
    form.add("access_token", pageAccessToken);
    // The text already ends with the link; /feed also gets it separately for the link preview
    form.add("message", content.message());
    String path;
    if (content.hasPhoto()) {
      path = "/{pageId}/photos";
      form.add("source", photoPart(content));
    } else {
      path = "/{pageId}/feed";
      form.add("link", content.link());
    }

    Map<String, Object> answer;
    try {
      answer =
          restClient
              .post()
              .uri(path, pageId)
              .contentType(MediaType.MULTIPART_FORM_DATA)
              .body(form)
              .retrieve()
              .body(JSON);
    } catch (RestClientException ex) {
      throw new SocialPublishException("Facebook did not accept the post", ex);
    }

    // /photos answers {"id": photo id, "post_id": post id}, /feed answers {"id": post id}
    Object postId = answer == null ? null : answer.getOrDefault("post_id", answer.get("id"));
    if (postId == null) {
      throw new SocialPublishException("Facebook answered without a post id");
    }
    return postId.toString();
  }

  @Override
  public void update(String postId, String message) {
    MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
    form.add("access_token", pageAccessToken);
    form.add("message", message);

    Map<String, Object> answer;
    try {
      answer =
          restClient
              .post()
              .uri("/{postId}", postId)
              .contentType(MediaType.MULTIPART_FORM_DATA)
              .body(form)
              .retrieve()
              .body(JSON);
    } catch (RestClientException ex) {
      throw new SocialPublishException("Facebook did not accept the change of the post", ex);
    }
    // Facebook answers {"success": true}
    if (answer == null || !Boolean.TRUE.equals(answer.get("success"))) {
      throw new SocialPublishException("Facebook did not confirm the change of the post");
    }
  }

  @Override
  public void delete(String postId) {
    Map<String, Object> answer;
    try {
      answer =
          restClient
              .delete()
              .uri("/{postId}?access_token={token}", postId, pageAccessToken)
              .retrieve()
              .body(JSON);
    } catch (RestClientException ex) {
      throw new SocialPublishException("Facebook did not delete the post", ex);
    }
    // Facebook answers {"success": true}
    if (answer == null || !Boolean.TRUE.equals(answer.get("success"))) {
      throw new SocialPublishException("Facebook did not confirm the deletion of the post");
    }
  }

  private static HttpEntity<ByteArrayResource> photoPart(SocialPostContent content) {
    ByteArrayResource file =
        new ByteArrayResource(content.photo()) {
          @Override
          public String getFilename() {
            return "photo";
          }
        };
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.parseMediaType(content.photoContentType()));
    return new HttpEntity<>(file, headers);
  }
}
