package com.happytails.adoption.config;

import com.happytails.adoption.service.FacebookSocialPublisher;
import com.happytails.adoption.service.SocialPublisher;
import java.net.http.HttpClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(SocialProperties.class)
public class SocialConfig {

  /** The real Facebook publisher; created only when {@code social.provider=facebook}. */
  @Bean
  @ConditionalOnProperty(name = "social.provider", havingValue = "facebook")
  public SocialPublisher facebookSocialPublisher(SocialProperties properties) {
    if (properties.pageId() == null
        || properties.pageId().isBlank()
        || properties.pageAccessToken() == null
        || properties.pageAccessToken().isBlank()) {
      throw new IllegalStateException(
          "SOCIAL_PROVIDER=facebook needs FACEBOOK_PAGE_ID and FACEBOOK_PAGE_ACCESS_TOKEN");
    }
    HttpClient httpClient = HttpClient.newBuilder().connectTimeout(properties.timeout()).build();
    JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
    requestFactory.setReadTimeout(properties.timeout());
    return new FacebookSocialPublisher(
        RestClient.builder().requestFactory(requestFactory).baseUrl(properties.graphUrl()).build(),
        properties.pageId(),
        properties.pageAccessToken());
  }
}
