package com.happytails.adoption.config;

import com.happytails.adoption.service.OsrmRoutingService;
import com.happytails.adoption.service.RoutingService;
import java.net.http.HttpClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(RoutingProperties.class)
public class RoutingConfig {

    /** The real routing service; created only when {@code routing.provider=osrm}. */
    @Bean
    @ConditionalOnProperty(name = "routing.provider", havingValue = "osrm")
    public RoutingService osrmRoutingService(RoutingProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(properties.timeout()).build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.timeout());

        RestClient restClient =
                OsrmRoutingService.createClient(
                        properties, RestClient.builder().requestFactory(requestFactory));
        return new OsrmRoutingService(restClient);
    }
}