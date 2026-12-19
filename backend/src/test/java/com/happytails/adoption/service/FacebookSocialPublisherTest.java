package com.happytails.adoption.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.happytails.adoption.exception.SocialPublishException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class FacebookSocialPublisherTest {

  private static final String GRAPH = "https://graph.facebook.test/v23.0";
  private static final String LINK = "https://happytails.test/animals/1";
  private static final String MESSAGE = "Мира търси дом! " + LINK;

  private MockRestServiceServer server;
  private FacebookSocialPublisher publisher;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder().baseUrl(GRAPH);
    server = MockRestServiceServer.bindTo(builder).build();
    publisher = new FacebookSocialPublisher(builder.build(), "PAGE", "TOKEN");
  }

  @Test
  void postsThePhotoWithTheTextAndReturnsThePostId() {
    server
        .expect(requestTo(GRAPH + "/PAGE/photos"))
        .andExpect(method(HttpMethod.POST))
        .andExpect(
            content()
                .string(
                    allOf(
                        containsString("name=\"access_token\""),
                        containsString("TOKEN"),
                        containsString("name=\"source\"; filename=\"photo\""),
                        containsString("Content-Type: image/jpeg"))))
        .andRespond(
            withSuccess("{\"id\":\"111\",\"post_id\":\"PAGE_222\"}", MediaType.APPLICATION_JSON));

    String postId =
        publisher.publish(
            new SocialPostContent(
                MESSAGE, LINK, "jpeg".getBytes(StandardCharsets.UTF_8), "image/jpeg"));

    assertThat(postId).isEqualTo("PAGE_222");
    server.verify();
  }

  @Test
  void postsTextWithTheLinkWhenThereIsNoPhoto() {
    server
        .expect(requestTo(GRAPH + "/PAGE/feed"))
        .andExpect(method(HttpMethod.POST))
        .andExpect(
            content()
                .string(
                    allOf(
                        containsString("name=\"link\""),
                        containsString(LINK),
                        not(containsString("name=\"source\"")))))
        .andRespond(withSuccess("{\"id\":\"PAGE_333\"}", MediaType.APPLICATION_JSON));

    String postId = publisher.publish(new SocialPostContent(MESSAGE, LINK, null, null));

    assertThat(postId).isEqualTo("PAGE_333");
    server.verify();
  }

  @Test
  void anErrorFromFacebookBecomesSocialPublishException() {
    server
        .expect(requestTo(GRAPH + "/PAGE/feed"))
        .andRespond(
            withBadRequest()
                .body("{\"error\":{\"message\":\"Invalid OAuth access token.\"}}")
                .contentType(MediaType.APPLICATION_JSON));

    assertThatThrownBy(() -> publisher.publish(new SocialPostContent(MESSAGE, LINK, null, null)))
        .isInstanceOf(SocialPublishException.class);
  }

  @Test
  void anAnswerWithoutPostIdIsAnError() {
    server
        .expect(requestTo(GRAPH + "/PAGE/feed"))
        .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

    assertThatThrownBy(() -> publisher.publish(new SocialPostContent(MESSAGE, LINK, null, null)))
        .isInstanceOf(SocialPublishException.class);
  }

  @Test
  void changesTheTextOfAPost() {
    server
        .expect(requestTo(GRAPH + "/PAGE_222"))
        .andExpect(method(HttpMethod.POST))
        .andExpect(
            content()
                .string(
                    allOf(
                        containsString("name=\"message\""),
                        containsString("TOKEN"),
                        not(containsString("name=\"source\"")))))
        .andRespond(withSuccess("{\"success\":true}", MediaType.APPLICATION_JSON));

    publisher.update("PAGE_222", "Мира намери дом!");

    server.verify();
  }

  @Test
  void aChangeThatFacebookDoesNotConfirmIsAnError() {
    server
        .expect(requestTo(GRAPH + "/PAGE_222"))
        .andRespond(withSuccess("{\"success\":false}", MediaType.APPLICATION_JSON));

    assertThatThrownBy(() -> publisher.update("PAGE_222", "Мира намери дом!"))
        .isInstanceOf(SocialPublishException.class);
  }

  @Test
  void anErrorWhileChangingBecomesSocialPublishException() {
    server.expect(requestTo(GRAPH + "/PAGE_222")).andRespond(withBadRequest());

    assertThatThrownBy(() -> publisher.update("PAGE_222", "Мира намери дом!"))
        .isInstanceOf(SocialPublishException.class);
  }

  @Test
  void deletesThePost() {
    server
        .expect(requestTo(GRAPH + "/PAGE_222?access_token=TOKEN"))
        .andExpect(method(HttpMethod.DELETE))
        .andRespond(withSuccess("{\"success\":true}", MediaType.APPLICATION_JSON));

    publisher.delete("PAGE_222");

    server.verify();
  }

  @Test
  void aDeletionThatFacebookDoesNotConfirmIsAnError() {
    server
        .expect(requestTo(GRAPH + "/PAGE_222?access_token=TOKEN"))
        .andRespond(withSuccess("{\"success\":false}", MediaType.APPLICATION_JSON));

    assertThatThrownBy(() -> publisher.delete("PAGE_222"))
        .isInstanceOf(SocialPublishException.class);
  }

  @Test
  void anErrorWhileDeletingBecomesSocialPublishException() {
    server.expect(requestTo(GRAPH + "/PAGE_222?access_token=TOKEN")).andRespond(withBadRequest());

    assertThatThrownBy(() -> publisher.delete("PAGE_222"))
        .isInstanceOf(SocialPublishException.class);
  }
}
