package com.vibelink.service;

import com.vibelink.entity.AppSession;
import com.vibelink.repository.AppSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SpotifyAuthService {

    private final WebClient spotifyAccountsClient;
    private final AppSessionRepository sessionRepo;

    @Value("${app.spotify.client-id}")
    private String clientId;
    @Value("${app.spotify.client-secret}")
    private String clientSecret;
    @Value("${app.spotify.redirect-uri}")
    private String redirectUri;
    @Value("${app.spotify.scope}")
    private String scope;

    public String buildAuthorizeUrl(String state) {
        return "https://accounts.spotify.com/authorize?response_type=code" +
                "&client_id=" + clientId +
                "&scope=" + urlEncode(scope) +
                "&redirect_uri=" + urlEncode(redirectUri) +
                (state != null ? ("&state=" + urlEncode(state)) : "");
    }

    public Map<String, Object> exchangeCodeForToken(String code) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "authorization_code");
        form.add("code", code);
        form.add("redirect_uri", redirectUri);

        String basic = Base64.getEncoder()
                .encodeToString((clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));

        Map<String, Object> resp = spotifyAccountsClient.post()
                .uri("/api/token")
                .header("Authorization", "Basic " + basic)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(BodyInserters.fromFormData(form))
                .retrieve()
                .bodyToMono(Map.class)
                .onErrorResume(e -> Mono.error(new RuntimeException("Token exchange failed: " + e.getMessage())))
                .block();

        return resp;
    }

    public Map<String, Object> refreshAccessToken(String refreshToken) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "refresh_token");
        form.add("refresh_token", refreshToken);

        String basic = Base64.getEncoder()
                .encodeToString((clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));

        return spotifyAccountsClient.post()
                .uri("/api/token")
                .header("Authorization", "Basic " + basic)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(BodyInserters.fromFormData(form))
                .retrieve()
                .bodyToMono(Map.class)
                .block();
    }

    public AppSession createOrUpdateSession(String spotifyUserId, String accessToken, String refreshToken, long expiresInSec) {
        AppSession session = sessionRepo.findBySpotifyUserId(spotifyUserId)
                .orElseGet(() -> AppSession.builder()
                        .appToken(UUID.randomUUID().toString())
                        .spotifyUserId(spotifyUserId)
                        .createdAt(Instant.now())
                        .build());
        session.setAccessToken(accessToken);
        if (refreshToken != null) session.setRefreshToken(refreshToken);
        session.setAccessTokenExpiresAt(Instant.now().plusSeconds(expiresInSec - 30));
        return sessionRepo.save(session);
    }

    public AppSession requireSession(String appToken) {
        return sessionRepo.findByAppToken(appToken)
                .orElseThrow(() -> new RuntimeException("Invalid X-App-Token"));
    }

    private static String urlEncode(String s) {
        return java.net.URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
