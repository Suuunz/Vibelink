package com.vibelink.service;

import com.vibelink.dto.ArtistDto;
import com.vibelink.dto.ProfileDto;
import com.vibelink.util.Mapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SpotifyDataService {

    private final WebClient spotifyApiClient;

    private Map<String, Object> get(WebClient client, String path, String accessToken) {
        return client.get()
                .uri(path)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .retrieve()
                .bodyToMono(Map.class)
                .block();
    }

    public ProfileDto getProfile(String accessToken) {
        Map<String, Object> me = get(spotifyApiClient, "/me", accessToken);
        return Mapper.mapProfile(me);
    }

    public List<ArtistDto> getTopArtists(String accessToken, int limit, String timeRange) {
        String path = "/me/top/artists?limit=" + limit + "&time_range=" + timeRange;
        Map<String, Object> resp = get(spotifyApiClient, path, accessToken);
        List<Map<String, Object>> items = (List<Map<String, Object>>) resp.getOrDefault("items", Collections.emptyList());
        return Mapper.mapArtists(items);
    }

    public List<String> getTopTracksByArtists(String accessToken, List<String> artistIds, int takeEach) {
        List<String> uris = new ArrayList<>();
        for (String aId : artistIds) {
            Map<String, Object> resp = get(spotifyApiClient, "/artists/" + aId + "/top-tracks?market=from_token", accessToken);
            List<Map<String, Object>> tracks = (List<Map<String, Object>>) resp.getOrDefault("tracks", Collections.emptyList());
            for (int i = 0; i < Math.min(takeEach, tracks.size()); i++) {
                uris.add((String) tracks.get(i).get("uri"));
            }
        }
        return uris.stream().distinct().collect(Collectors.toList());
    }

    public String createPlaylist(String accessToken, String userId, String name, String description, boolean isPublic) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("description", description);
        body.put("public", isPublic);

        Map<String, Object> resp = spotifyApiClient.post()
                .uri("/users/" + userId + "/playlists")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .bodyValue(body)
                .retrieve()
                .bodyToMono(Map.class)
                .block();

        return (String) resp.get("id");
    }

    public void addTracksToPlaylist(String accessToken, String playlistId, List<String> trackUris) {
        if (CollectionUtils.isEmpty(trackUris)) return;

        Map<String, Object> body = new HashMap<>();
        body.put("uris", trackUris);

        spotifyApiClient.post()
                .uri("/playlists/" + playlistId + "/tracks")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .bodyValue(body)
                .retrieve()
                .bodyToMono(Map.class)
                .block();
    }
}
