package com.jpoparchive.back.concert.service;

import com.jpoparchive.back.concert.client.SetlistClient;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.boot.test.context.SpringBootTest;

import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;


@SpringBootTest
@ActiveProfiles({"dev", "mysql", "auth-local"})
@EnabledIfEnvironmentVariable(
        named = "RUN_ARTIST_LINK_TEST",
        matches = "true"
)
class ConcertArtistLinkServiceTest {

    @MockitoBean
    private SetlistClient setlistClient;

    @Autowired
    private ConcertArtistLinkService artistLinkService;


    @Test
    void linkAllUnmatchedArtistsTest() {

        artistLinkService.linkAllUnmatchedArtists();
    }
}