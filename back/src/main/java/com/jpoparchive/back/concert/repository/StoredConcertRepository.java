package com.jpoparchive.back.concert.repository;

import com.jpoparchive.back.concert.dto.ConcertResponse;
import com.jpoparchive.back.concert.dto.ConcertSessionResponse;

import lombok.RequiredArgsConstructor;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import com.jpoparchive.back.concert.dto.SetlistResponse;
import com.jpoparchive.back.concert.dto.SetlistSongResponse;

import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;


// DB 공연 정보 조회
@Repository
@RequiredArgsConstructor
public class StoredConcertRepository {

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;


    // 공연 기본 정보
    public record ConcertInfo(
            Long concertId,
            String setlistId,
            String title,
            LocalDate concertDate,
            String venue,
            String city,
            String countryCode,
            String imageUrl,
            String sourceUrl,
            String status
    ) {}


    // DB에 등록된 외부 공연 기본 정보 조회
    public Optional<ConcertInfo> findConcert(
            Long concertId
    ) {

        return jdbc.query("""
                SELECT
                    c.concert_id,
                    c.name,
                    cs.concert_date,
                    cs.venue_name,
                    cs.region,
                    cs.country,
                    c.image_url,
                    c.status,
                    s.setlist_id,
                    s.source_url

                FROM concerts c

                JOIN concert_sessions cs
                    ON c.concert_id = cs.concert_id

                JOIN setlists s
                    ON cs.session_id = s.session_id

                WHERE c.concert_id = ?

                ORDER BY cs.concert_date,
                         cs.session_id,
                         s.setlist_id

                LIMIT 1
                """,

                (rs, rowNum) -> new ConcertInfo(

                        rs.getLong("concert_id"),
                        rs.getString("setlist_id"),
                        rs.getString("name"),

                        rs.getObject(
                                "concert_date",
                                LocalDate.class
                        ),

                        rs.getString("venue_name"),
                        rs.getString("region"),
                        rs.getString("country"),
                        rs.getString("image_url"),
                        rs.getString("source_url"),
                        rs.getString("status")
                ),

                concertId

        ).stream().findFirst();
    }


    // 공연에 참여한 아티스트 목록 조회
    public List<ConcertResponse.ArtistSummary>
    findArtists(Long concertId) {

        return jdbc.query("""
                SELECT
                    ca.artist_id,
                    COALESCE(a.name, ca.artist_name)
                        AS artist_name

                FROM concert_artists ca

                LEFT JOIN artists a
                    ON ca.artist_id = a.artist_id

                WHERE ca.concert_id = ?

                ORDER BY ca.concert_artist_id
                """,

                (rs, rowNum) ->
                        new ConcertResponse.ArtistSummary(

                                rs.getString("artist_id"),
                                rs.getString("artist_name")
                        ),

                concertId
        );
    }


    // 공연 회차 목록 조회
    public List<ConcertSessionResponse> findSessions(
            Long concertId
    ) {

        return jdbc.query("""
                SELECT
                    session_id,
                    concert_date,
                    start_time,
                    status

                FROM concert_sessions

                WHERE concert_id = ?

                ORDER BY concert_date,
                         start_time,
                         session_id
                """,

                (rs, rowNum) ->
                        new ConcertSessionResponse(

                                rs.getLong("session_id"),

                                null,

                                rowNum + 1,

                                rs.getObject(
                                        "concert_date",
                                        LocalDate.class
                                ),

                                rs.getObject(
                                        "start_time",
                                        LocalTime.class
                                ),

                                rs.getString("status")
                        ),

                concertId
        );
    }

    // 해당 공연에 속한 회차인지 확인
    public boolean existsSession(
            Long concertId,
            Long sessionId
    ) {

        Integer count = jdbc.queryForObject("""
            SELECT COUNT(*)
            FROM concert_sessions
            WHERE concert_id = ?
              AND session_id = ?
            """,

                Integer.class,
                concertId,
                sessionId
        );

        return count != null && count > 0;
    }

    // 회차별 세트리스트 조회
    public List<SetlistSongResponse> findSetlistTracks(
            Long sessionId
    ) {

        // 동일 세트리스트의 JSON 중복 변환 방지
        Map<String, List<TrackMetadata>> metadataCache =
                new HashMap<>();

        return jdbc.query("""
            SELECT
                st.setlist_track_id,
                st.setlist_id,
                st.play_order,
                st.song_id,
                st.original_title,
                st.original_artist,
                st.extra_info,
                s.sections

            FROM setlist_tracks st

            JOIN setlists s
                ON st.setlist_id = s.setlist_id

            WHERE s.session_id = ?

            ORDER BY s.setlist_id,
                     st.play_order,
                     st.setlist_track_id
            """,

                (rs, rowNum) -> {

                    String setlistId =
                            rs.getString("setlist_id");

                    String sections =
                            rs.getString("sections");

                    int playOrder =
                            rs.getInt("play_order");

                    List<TrackMetadata> metadata =
                            metadataCache.computeIfAbsent(
                                    setlistId,
                                    id -> readTrackMetadata(sections)
                            );

                    TrackMetadata trackMetadata =
                            playOrder > 0
                                    && playOrder <= metadata.size()

                                    ? metadata.get(playOrder - 1)
                                    : new TrackMetadata(null, false);

                    return new SetlistSongResponse(

                            rs.getInt("setlist_track_id"),

                            rowNum + 1,

                            rs.getString("song_id"),

                            rs.getString("original_title"),

                            rs.getString("extra_info"),

                            trackMetadata.encore(),

                            trackMetadata.tape(),

                            rs.getString("original_artist")
                    );
                },

                sessionId
        );
    }

    // 세트리스트 곡 추가 정보
    private record TrackMetadata(
            Integer encore,
            boolean tape
    ) {}


    // 저장된 sections JSON에서 곡별 정보 복원
    private List<TrackMetadata> readTrackMetadata(
            String sections
    ) {

        if (sections == null || sections.isBlank()) {
            return List.of();
        }

        SetlistResponse.ConcertSet[] concertSets =
                objectMapper.readValue(
                        sections,
                        SetlistResponse.ConcertSet[].class
                );

        if (concertSets == null) {
            return List.of();
        }

        List<TrackMetadata> results =
                new ArrayList<>();

        for (SetlistResponse.ConcertSet section
                : concertSets) {

            if (section.song() == null) {
                continue;
            }

            for (SetlistResponse.Song song
                    : section.song()) {

                results.add(
                        new TrackMetadata(
                                section.encore(),
                                Boolean.TRUE.equals(song.tape())
                        )
                );
            }
        }

        return results;
    }
}