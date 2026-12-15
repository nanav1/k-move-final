package com.jpoparchive.back.music.service;

import com.jpoparchive.back.external.coverart.CoverArtClient;
import com.jpoparchive.back.external.musicbrainz.MusicBrainzClient;
import com.jpoparchive.back.external.spotify.SpotifyClient;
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
        Map<?,?> result = musicBrainzClient.search(request.type(), query);
        if ("artist".equals(request.type())) {
            List<?> artists = (List<?>) result.get("artists");

            List<Map<String, Object>> items = new ArrayList<>();

            for (Object item : artists) {
                Map<?,?> data = (Map<?,?>) item;
                Map<String, Object> artist = new LinkedHashMap<>();

                artist.put("artistId", data.get("id"));
                artist.put("name", data.get("name"));
                artist.put("imageUrl", null);
                artist.put("isFavorite", false);

                items.add(artist);
            }

            return Map.of("items", items);
        }

        // 앨범 검색
        if ("release-group".equals(request.type())) {
            List<?> releaseGroups = (List<?>) result.get("release-groups");
            List<Map<String, Object>> items = new ArrayList<>();

            for (Object item : releaseGroups) {
                Map<?,?> data = (Map<?,?>) item;

                List<?> artistCredits = (List<?>) data.get("artist-credit");
                Map<?,?> artistCredit = (Map<?,?>) artistCredits.get(0);
                Map<?,?> artist = (Map<?,?>) artistCredit.get("artist");

                Map<String, Object> album = new LinkedHashMap<>();

                album.put("albumId", data.get("id"));
                album.put("title", data.get("title"));
                album.put("releaseDate", data.get("first-release-date"));
                album.put("artistId", artist.get("id"));
                album.put("artistName", artist.get("name"));
                album.put("imageUrl", null);

                items.add(album);
            }

            return Map.of("items", items);
        }

        // 곡 검색
        if ("recording".equals(request.type())) {
            List<?> recordings = (List<?>) result.get("recordings");
            List<Map<String, Object>> items = new ArrayList<>();

            for (Object item : recordings) {
                Map<?,?> data = (Map<?,?>) item;

                List<?> artistCredits = (List<?>) data.get("artist-credit");
                Map<?,?> artistCredit = (Map<?,?>) artistCredits.get(0);
                Map<?,?> artist = (Map<?,?>) artistCredit.get("artist");

                Map<String, Object> song = new LinkedHashMap<>();

                song.put("songId", data.get("id"));
                song.put("title", data.get("title"));
                song.put("artistId", artist.get("id"));
                song.put("artistName", artist.get("name"));

                items.add(song);
            }

            return Map.of("items", items);
        }
        return result;
    }
    // 상세 검색
    public Map<?,?> detail(String type, String mbid){

        // 아티스트 상세 조회
        if ("artist".equals(type)){
            Map<?,?> result = musicBrainzClient.detail(
                    type, mbid, "release-groups+aliases+url-rels");

            List<?> relations = (List<?>) result.get("relations");
            String spotifyUrl = null;

            for (Object item : relations) {
                Map<?,?> relation = (Map<?,?>) item;
                Map<?,?> url = (Map<?,?>) relation.get("url");

                String resource = (String) url.get("resource");

                if (resource.startsWith("https://open.spotify.com/artist/")) {
                    spotifyUrl = resource;
                    break;
                }
            }

            String imageUrl = null;

            if (spotifyUrl != null) {
                Map<?,?> spotify = spotifyClient.getImage(spotifyUrl);
                imageUrl = (String) spotify.get("thumbnail_url");
            }

            System.out.println(imageUrl);

            Map<String, Object> artist = new LinkedHashMap<>();

            Map<?,?> lifeSpan = (Map<?,?>) result.get("life-span");
            String begin = (String) lifeSpan.get("begin");

            artist.put("artistId", result.get("id"));
            artist.put("name", result.get("name"));
            artist.put("country", result.get("country"));
            artist.put("startYear", begin == null ? null :
                    Integer.parseInt(begin.substring(0, 4)));
            artist.put("imageUrl", imageUrl);
            artist.put("isFavorite", false);


            // 별칭 추출
            List<?> aliases = (List<?>) result.get("aliases");
            List<String> aliasList = new ArrayList<>();

            for (Object item : aliases) {
                Map<?,?> alias = (Map<?,?>) item;
                aliasList.add((String) alias.get("name"));
            }

            artist.put("aliases", aliasList);

            // 앨범 목록 추출
            List<?> releaseGroups = (List<?>) result.get("release-groups");
            List<Map<String, Object>> albumList = new ArrayList<>();

            for (Object item : releaseGroups) {
                Map<?,?> releaseGroup = (Map<?,?>) item;

                Map<String, Object> album = new LinkedHashMap<>();

                album.put("albumId", releaseGroup.get("id"));
                album.put("title", releaseGroup.get("title"));
                album.put("releaseDate", releaseGroup.get("first-release-date"));
                album.put("type", releaseGroup.get("primary-type"));
                album.put("imageUrl", null);

                albumList.add(album);
            }

            // 최신순 정렬
            albumList.sort((a, b) ->
                    b.get("releaseDate").toString()
                            .compareTo(a.get("releaseDate").toString()));

            List<Map<String, Object>> recentAlbums =
                    albumList.subList(0, Math.min(3, albumList.size()));

            // 최근 앨범 이미지 조회
            for (Map<String, Object> album : recentAlbums) {
                String albumId = (String) album.get("albumId");

                Map<?,?> coverArt = coverArtClient.getCoverArt(albumId);
                List<?> images = (List<?>) coverArt.get("images");
                Map<?,?> imageMap = (Map<?,?>) images.get(0);

                String albumImageUrl = (String)
                        ((Map<?,?>) imageMap.get("thumbnails")).get("500");

                album.put("imageUrl", albumImageUrl);
            }

            Map<String, Object> response = new LinkedHashMap<>();

            response.put("artist", artist);
            response.put("recentAlbums", recentAlbums);


            return response;


        }

        // 앨범 상세 조회
        if ("release-group".equals(type)){
            Map<?,?> result = musicBrainzClient.detail(type, mbid, "artist-credits+releases+media");

            // 앨범 이미지
            Map<?,?> coverArt = coverArtClient.getCoverArt(mbid);
            List<?> images = (List<?>) coverArt.get("images");
            Map<?,?> imageMap = (Map<?,?>) images.get(0);
            String imageUrl = (String) ((Map<?,?>) imageMap.get("thumbnails")).get("500");
            Map<String, Object> album = new LinkedHashMap<>();

            // 아티스트 정보 추출
            List<?> artistCredits = (List<?>) result.get("artist-credit");
            Map<?,?> artistCredit = (Map<?,?>) artistCredits.get(0);
            Map<?,?> artist = (Map<?,?>) artistCredit.get("artist");


            album.put("albumId", result.get("id"));
            album.put("title", result.get("title"));
            album.put("releaseDate", result.get("first-release-date"));
            album.put("type", result.get("primary-type"));
            album.put("imageUrl", imageUrl);
            album.put("artistId", artist.get("id"));
            album.put("artistName", artist.get("name"));

            // 발매판 ID 추출
            List<?> releases = (List<?>) result.get("releases");
            Map<?,?> release = (Map<?,?>) releases.get(0);
            String releaseId = (String) release.get("id");

            album.put("releaseId", releaseId);

            // 수록곡 조회
            Map<?,?> releaseDetail = musicBrainzClient.detail(
                    "release",
                    releaseId,
                    "recordings"
            );

            List<?> media = (List<?>) releaseDetail.get("media");
            Map<?,?> mediaMap = (Map<?,?>) media.get(0);

            List<?> tracks = (List<?>) mediaMap.get("tracks");

            List<Map<String, Object>> trackList = new ArrayList<>();

            for (Object item : tracks) {
                Map<?,?> track = (Map<?,?>) item;
                Map<?,?> recording = (Map<?,?>) track.get("recording");

                Map<String, Object> song = new LinkedHashMap<>();

                song.put("trackId", track.get("id"));
                song.put("songId", recording.get("id"));
                song.put("discNo", mediaMap.get("position"));
                song.put("trackNumber", track.get("number"));
                song.put("trackPosition", track.get("position"));
                song.put("title", track.get("title"));
                song.put("durationMs", track.get("length"));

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
            Map<?,?> result = musicBrainzClient.detail(
                    type, mbid, "artist-credits+releases+release-groups+url-rels");

            List<?> relations = (List<?>) result.get("relations");
            String spotifyUrl = null;

            for (Object item : relations) {
                Map<?,?> relation = (Map<?,?>) item;
                Map<?,?> url = (Map<?,?>) relation.get("url");

                String resource = (String) url.get("resource");

                if (resource.startsWith("https://open.spotify.com/track/")) {
                    spotifyUrl = resource;
                    break;
                }
            }

            String imageUrl = null;

            if (spotifyUrl != null) {
                Map<?,?> spotify = spotifyClient.getImage(spotifyUrl);
                imageUrl = (String) spotify.get("thumbnail_url");
            }

            List<?> artistCredits = (List<?>) result.get("artist-credit");
            Map<?,?> artistCredit = (Map<?,?>) artistCredits.get(0);
            Map<?,?> artist = (Map<?,?>) artistCredit.get("artist");

            Map<String, Object> song = new LinkedHashMap<>();

            song.put("songId", result.get("id"));
            song.put("title", result.get("title"));
            song.put("artistId", artist.get("id"));
            song.put("artistName", artist.get("name"));
            song.put("releaseDate", result.get("first-release-date"));
            song.put("durationMs", result.get("length"));
            song.put("imageUrl", imageUrl);
            song.put("imageSourceUrl", spotifyUrl);


            List<?> releases = (List<?>) result.get("releases");
            Map<String, Map<String, Object>> albums = new LinkedHashMap<>();

            for (Object item : releases) {
                Map<?,?> release = (Map<?,?>) item;
                Map<?,?> releaseGroup = (Map<?,?>) release.get("release-group");

                String albumId = (String) releaseGroup.get("id");

                Map<String, Object> album = new LinkedHashMap<>();

                album.put("albumId", albumId);
                album.put("title", releaseGroup.get("title"));
                album.put("releaseDate", releaseGroup.get("first-release-date"));
                album.put("type", releaseGroup.get("primary-type"));
                album.put("imageUrl", null);

                albums.putIfAbsent(albumId, album);
            }

            // 수록 앨범 이미지 조회
            for (Map<String, Object> album : albums.values()) {
                String albumId = (String) album.get("albumId");

                Map<?,?> coverArt = coverArtClient.getCoverArt(albumId);
                List<?> images = (List<?>) coverArt.get("images");
                Map<?,?> imageMap = (Map<?,?>) images.get(0);

                String albumImageUrl = (String)
                        ((Map<?,?>) imageMap.get("thumbnails")).get("500");

                album.put("imageUrl", albumImageUrl);
            }

            Map<String, Object> response = new LinkedHashMap<>();

            response.put("song", song);
            response.put("albums", albums.values());

            return response;
        }
        // 그 외 기본 정보
        return musicBrainzClient.detail(type, mbid);
    }
}
