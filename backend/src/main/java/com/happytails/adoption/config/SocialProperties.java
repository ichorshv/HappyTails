package com.happytails.adoption.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings of the Facebook posts. The values and their defaults are in application.properties. The
 * provider is "fake" by default, so tests and local runs never post; set SOCIAL_PROVIDER=facebook
 * to post on the real page. The page token comes only from the environment.
 *
 * @param provider "fake" or "facebook"
 * @param graphUrl address of the Facebook Graph API, with its version
 * @param pageId id of the shelter's Facebook page
 * @param pageAccessToken page access token with the right to publish on the page
 * @param timeout how long to wait for Facebook before giving up
 */
@ConfigurationProperties(prefix = "social")
public record SocialProperties(
    String provider, String graphUrl, String pageId, String pageAccessToken, Duration timeout) {}
