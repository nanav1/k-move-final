package com.jpoparchive.back.external.spotify.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SpotifyOEmbedResponse(
        @JsonProperty("thumbnail_url") String thumbnailUrl
) {}