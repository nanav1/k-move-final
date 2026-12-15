package com.jpoparchive.back.music.util;

import com.jpoparchive.back.external.musicbrainz.dto.MbDetailResponses;
import com.jpoparchive.back.external.musicbrainz.dto.MbSearchResponses;
import lombok.experimental.UtilityClass;

import java.util.List;

@UtilityClass
public class MusicBrainzUtils {

    // 첫 번째 아티스트 정보 추출
    public MbSearchResponses.Artist firstArtist(
            List<MbSearchResponses.ArtistCredit> credits) {

        if (credits == null || credits.isEmpty() || credits.get(0) == null) {
            return null;
        }

        return credits.get(0).artist();
    }

    // Spotify URL 추출
    public String findSpotifyUrl(
            List<MbDetailResponses.Relation> relations,
            String type) {

        if (relations == null) {
            return null;
        }

        String prefix = "https://open.spotify.com/" + type + "/";

        for (MbDetailResponses.Relation relation : relations) {
            if (relation == null || relation.url() == null) {
                continue;
            }

            String resource = relation.url().resource();

            if (resource != null && resource.startsWith(prefix)) {
                return resource;
            }
        }

        return null;
    }
}