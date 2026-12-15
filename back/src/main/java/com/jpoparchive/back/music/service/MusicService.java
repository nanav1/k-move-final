package com.jpoparchive.back.music.service;

import com.jpoparchive.back.external.coverart.CoverArtClient;
import com.jpoparchive.back.external.musicbrainz.MusicBrainzClient;
import com.jpoparchive.back.external.musicbrainz.dto.MbSearchResponses;
import com.jpoparchive.back.external.musicbrainz.dto.MbDetailResponses;
import com.jpoparchive.back.external.spotify.SpotifyClient;
import com.jpoparchive.back.external.spotify.dto.SpotifyOEmbedResponse;
import com.jpoparchive.back.music.dto.SearchRequest;
import com.jpoparchive.back.music.search.LuceneQueryBuilder;
import org.springframework.stereotype.Service;

import java.security.Key;
import java.text.Normalizer;
import java.util.*;

@Service
public class MusicService {

    private final MusicBrainzClient musicBrainzClient;
    private final LuceneQueryBuilder luceneQueryBuilder;
    private final CoverArtClient coverArtClient;
    private final SpotifyClient spotifyClient;

    public MusicService(MusicBrainzClient musicBrainzClient, LuceneQueryBuilder luceneQueryBuilder, CoverArtClient coverArtClient,
                        SpotifyClient spotifyClient){
        this.musicBrainzClient = musicBrainzClient;
        this.luceneQueryBuilder = luceneQueryBuilder;
        this.coverArtClient = coverArtClient;
        this.spotifyClient = spotifyClient;
    }
    // 검색
    public Map<?,?> search(SearchRequest request){

        String keyword = request.query();

        // 검색어 정규화
        keyword = Normalizer.normalize(keyword, Normalizer.Form.NFKC);
        keyword = keyword.trim();
        keyword = keyword.toLowerCase(Locale.ROOT);
        keyword = keyword.replaceAll("\\s+"," ");

        String query = luceneQueryBuilder.build(
                request.type(), keyword);

        System.out.println("최종 검색 조건: " + query);
        if ("artist".equals(request.type())) {
            MbSearchResponses.ArtistSearch result = musicBrainzClient.searchArtists(query);
            List<Map<String, Object>> items = new ArrayList<>();

            for (MbSearchResponses.Artist data : result.artists()) {
                Map<String, Object> artist = new LinkedHashMap<>();

                artist.put("artistId", data.id());
                artist.put("name", data.name());
                artist.put("imageUrl", null);
                artist.put("isFavorite", false);

                items.add(artist);
            }

            return Map.of("items", items);
        }

        // 앨범 검색
        if ("release-group".equals(request.type())) {
            MbSearchResponses.ReleaseGroupSearch result = musicBrainzClient.searchReleaseGroups(query);
            List<Map<String, Object>> items = new ArrayList<>();

            for (MbSearchResponses.ReleaseGroup data : result.releaseGroups()) {
                MbSearchResponses.Artist artist = data.artistCredits().get(0).artist();
                Map<String, Object> album = new LinkedHashMap<>();

                album.put("albumId", data.id());
                album.put("title", data.title());
                album.put("releaseDate", data.firstReleaseDate());
                album.put("artistId", artist.id());
                album.put("artistName", artist.name());
                album.put("imageUrl", null);

                items.add(album);
            }

            return Map.of("items", items);
        }

        // 곡 검색
        if ("recording".equals(request.type())) {
            MbSearchResponses.RecordingSearch result = musicBrainzClient.searchRecordings(query);
            List<Map<String, Object>> items = new ArrayList<>();

            for (MbSearchResponses.Recording data : result.recordings()) {
                MbSearchResponses.Artist artist = data.artistCredits().get(0).artist();
                Map<String, Object> song = new LinkedHashMap<>();

                song.put("songId", data.id());
                song.put("title", data.title());
                song.put("artistId", artist.id());
                song.put("artistName", artist.name());

                items.add(song);
            }

            return Map.of("items", items);
        }
        return musicBrainzClient.search(request.type(), query);
    }
    // 상세 검색
    public Map<?,?> detail(String type, String mbid){

        // 아티스트 상세 조회
        if ("artist".equals(type)){
            var result = musicBrainzClient.getArtist(mbid);

            var relations = result.relations();
            String spotifyUrl = null;

            for (var relation : safeList(relations)) {
                if (relation == null || relation.url() == null) continue;
                String resource = relation.url().resource();
                if (resource == null) continue;

                if (resource.startsWith("https://open.spotify.com/artist/")) {
                    spotifyUrl = resource;
                    break;
                }
            }

            String imageUrl = null;

            if (spotifyUrl != null) {
                SpotifyOEmbedResponse spotify = spotifyClient.getImage(spotifyUrl);
                imageUrl = spotify.thumbnailUrl();
            }

            System.out.println(imageUrl);

            Map<String, Object> artist = new LinkedHashMap<>();

            String begin = result.lifeSpan() == null ? null : result.lifeSpan().begin();

            artist.put("artistId", result.id());
            artist.put("name", result.name());
            artist.put("country", result.country());
            artist.put("startYear", parseYear(begin));
            artist.put("imageUrl", imageUrl);
            artist.put("isFavorite", false);


            // 별칭 추출
            var aliases = result.aliases();
            List<String> aliasList = new ArrayList<>();

            for (var alias : safeList(aliases)) {
                aliasList.add(alias.name());
            }

            artist.put("aliases", aliasList);

            // 앨범 목록 추출
            var releaseGroups = result.releaseGroups();
            List<Map<String, Object>> albumList = new ArrayList<>();

            for (var releaseGroup : safeList(releaseGroups)) {

                Map<String, Object> album = new LinkedHashMap<>();

                album.put("albumId", releaseGroup.id());
                album.put("title", releaseGroup.title());
                album.put("releaseDate", releaseGroup.firstReleaseDate());
                album.put("type", releaseGroup.primaryType());
                album.put("imageUrl", null);

                albumList.add(album);
            }

            // 최신순 정렬
            albumList.sort((a, b) ->
                    Comparator.nullsLast(Comparator.<String>reverseOrder())
                            .compare((String) a.get("releaseDate"), (String) b.get("releaseDate")));

            List<Map<String, Object>> recentAlbums =
                    albumList.subList(0, Math.min(3, albumList.size()));

            // 최근 앨범 이미지 URL 생성
            for (Map<String, Object> album : recentAlbums) {
                String albumId = (String) album.get("albumId");
                album.put("imageUrl", coverArtClient.getCoverUrl(albumId));
            }

            Map<String, Object> response = new LinkedHashMap<>();

            response.put("artist", artist);
            response.put("recentAlbums", recentAlbums);


            return response;


        }

        // 앨범 상세 조회
        if ("release-group".equals(type)){
            var result = musicBrainzClient.getReleaseGroup(mbid);

            // 앨범 이미지 URL 생성
            String imageUrl = coverArtClient.getCoverUrl(mbid);
            Map<String, Object> album = new LinkedHashMap<>();

            // 아티스트 정보 추출
            var artist = firstArtist(result.artistCredits());


            album.put("albumId", result.id());
            album.put("title", result.title());
            album.put("releaseDate", result.firstReleaseDate());
            album.put("type", result.primaryType());
            album.put("imageUrl", imageUrl);
            album.put("artistId", artist == null ? null : artist.id());
            album.put("artistName", artist == null ? null : artist.name());

            // 발매판 ID 추출
            var releases = safeList(result.releases());
            String releaseId = releases.isEmpty() ? null : releases.get(0).id();

            album.put("releaseId", releaseId);

            // 수록곡 조회
            var releaseDetail = releaseId == null ? null : musicBrainzClient.getRelease(releaseId);
            var media = releaseDetail == null ? List.<MbDetailResponses.Medium>of() : safeList(releaseDetail.media());
            var mediaMap = media.isEmpty() ? null : media.get(0);
            var tracks = mediaMap == null ? List.<MbDetailResponses.Track>of() : safeList(mediaMap.tracks());

            List<Map<String, Object>> trackList = new ArrayList<>();

            for (var track : tracks) {
                var recording = track.recording();

                Map<String, Object> song = new LinkedHashMap<>();

                song.put("trackId", track.id());
                song.put("songId", recording == null ? null : recording.id());
                song.put("discNo", mediaMap.position());
                song.put("trackNumber", track.number());
                song.put("trackPosition", track.position());
                song.put("title", track.title());
                song.put("durationMs", track.length());

                trackList.add(song);
            }

            album.put("trackCount", trackList.size());


            Map<String, Object> response = new LinkedHashMap<>();
            response.put("album", album);
            response.put("tracks", trackList);
            return response;
        }

        // 곡 상세 조회
        if ("recording".equals(type)){
            var result = musicBrainzClient.getRecording(mbid);

            var relations = result.relations();
            String spotifyUrl = null;

            for (var relation : safeList(relations)) {
                if (relation == null || relation.url() == null) continue;
                String resource = relation.url().resource();
                if (resource == null) continue;

                if (resource.startsWith("https://open.spotify.com/track/")) {
                    spotifyUrl = resource;
                    break;
                }
            }

            String imageUrl = null;

            if (spotifyUrl != null) {
                SpotifyOEmbedResponse spotify = spotifyClient.getImage(spotifyUrl);
                imageUrl = spotify.thumbnailUrl();
            }

            var artist = firstArtist(result.artistCredits());

            Map<String, Object> song = new LinkedHashMap<>();

            song.put("songId", result.id());
            song.put("title", result.title());
            song.put("artistId", artist == null ? null : artist.id());
            song.put("artistName", artist == null ? null : artist.name());
            song.put("releaseDate", result.firstReleaseDate());
            song.put("durationMs", result.length());
            song.put("imageUrl", imageUrl);
            song.put("imageSourceUrl", spotifyUrl);


            var releases = result.releases();
            Map<String, Map<String, Object>> albums = new LinkedHashMap<>();

            for (var release : safeList(releases)) {
                var releaseGroup = release.releaseGroup();
                if (releaseGroup == null || releaseGroup.id() == null) continue;
                String albumId = releaseGroup.id();

                Map<String, Object> album = new LinkedHashMap<>();

                album.put("albumId", albumId);
                album.put("title", releaseGroup.title());
                album.put("releaseDate", releaseGroup.firstReleaseDate());
                album.put("type", releaseGroup.primaryType());
                album.put("imageUrl", null);

                albums.putIfAbsent(albumId, album);
            }

            // 수록 앨범 이미지 URL 생성
            for (Map<String, Object> album : albums.values()) {
                String albumId = (String) album.get("albumId");
                album.put("imageUrl", coverArtClient.getCoverUrl(albumId));
            }

            Map<String, Object> response = new LinkedHashMap<>();

            response.put("song", song);
            response.put("albums", albums.values());

            return response;
        }
        // 그 외 기본 정보
        return musicBrainzClient.detail(type, mbid);
    }
    private static <T> List<T> safeList(List<T> values) {
        return values == null ? List.of() : values;
    }

    private static MbSearchResponses.Artist firstArtist(List<MbSearchResponses.ArtistCredit> credits) {
        return credits == null || credits.isEmpty() || credits.get(0) == null
                ? null : credits.get(0).artist();
    }

    private static Integer parseYear(String begin) {
        if (begin == null || begin.length() < 4) return null;
        try {
            return Integer.parseInt(begin.substring(0, 4));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
