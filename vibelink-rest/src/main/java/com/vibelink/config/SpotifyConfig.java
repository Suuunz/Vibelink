package com.vibelink.config;


import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;


@Configuration
public class SpotifyConfig {


    @Bean
    public WebClient spotifyAccountsClient() {
        return WebClient.builder()
                .baseUrl("https://accounts.spotify.com")
                .exchangeStrategies(ExchangeStrategies.builder()
                        .codecs(cfg -> cfg.defaultCodecs().maxInMemorySize(10 * 1024 * 1024))
                        .build())
                .build();
    }


    @Bean
    public WebClient spotifyApiClient() {
        return WebClient.builder()
                .baseUrl("https://api.spotify.com/v1")
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .build();
    }
}