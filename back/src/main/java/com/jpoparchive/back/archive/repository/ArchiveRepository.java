package com.jpoparchive.back.archive.repository;

import com.jpoparchive.back.archive.dto.ArchiveResponse;

import com.jpoparchive.back.review.entity.Review;

import lombok.RequiredArgsConstructor;

import org.springframework.jdbc.core.namedparam
        .NamedParameterJdbcTemplate;

import org.springframework.jdbc.core.namedparam
        .MapSqlParameterSource;

import org.springframework.stereotype.Repository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.*;
import java.util.*;

@Repository
@RequiredArgsConstructor
public class ArchiveRepository {

    private final NamedParameterJdbcTemplate jdbc;

    private final JsonMapper jsonMapper =
            JsonMapper.builder().build();


    // 예정 공연 조회 조건
    private static final String UPCOMING_CONDITION = """
        WHERE (
            cs.concert_date > :today
            OR (
                cs.concert_date = :today
                AND (
                    cs.start_time IS NULL
                    OR cs.start_time >= :currentTime
                )
            )
        )
        AND (
            cs.end_at IS NULL
            OR cs.end_at > :now
        )
        AND cs.status NOT IN (
            'CANCELLED', 'CANCELED',
            'POSTPONED', 'COMPLETED',
            'ENDED', 'IN_PROGRESS'
        )
        AND c.status NOT IN (
            'CANCELLED', 'CANCELED',
            'POSTPONED', 'COMPLETED', 'ENDED'
        )
        """;


    // 관심 아티스트 연결 조건
    private static final String FAVORITE_CONDITION = """
        AND EXISTS (
            SELECT 1
            FROM concert_artists ca
            JOIN favorites f
                ON ca.artist_id = f.artist_id
            WHERE ca.concert_id = c.concert_id
              AND f.member_id = :memberId
        )
        """;


    // 1. 관심 아티스트 수
    public long countFavorites(Long memberId) {

        return count("""
            SELECT COUNT(*)
            FROM favorites
            WHERE member_id = :memberId
            """, params(memberId));
    }


    // 2. 작성한 전체 기록 수
    public long countRecords(Long memberId) {

        return count("""
            SELECT COUNT(*)
            FROM reviews
            WHERE member_id = :memberId
            """, params(memberId));
    }


    // 3. 다녀온 공연 회차 수
    public long countAttended(Long memberId) {

        return count("""
            SELECT COUNT(DISTINCT rs.session_id)
            FROM reviews r
            JOIN review_sessions rs
                ON r.review_id = rs.review_id
            WHERE r.member_id = :memberId
              AND r.review_type = 'CONCERT'
            """, params(memberId));
    }


    // 4. 예정 공연 회차 수
    public long countUpcoming(Long memberId) {

        String sql = """
            SELECT COUNT(DISTINCT cs.session_id)
            FROM concert_sessions cs
            JOIN concerts c
                ON cs.concert_id = c.concert_id
            """ + UPCOMING_CONDITION
                + FAVORITE_CONDITION;

        return count(sql, params(memberId));
    }


    // 5. 예정 공연 목록
    public List<ArchiveResponse.UpcomingConcert>
    findUpcomingConcerts(Long memberId) {

        String sql = """
            SELECT
                c.concert_id,
                cs.session_id,
                c.name AS title,
                COALESCE(a.name, ca.artist_name)
                    AS artist_name,
                a.image_url AS artist_image_url,
                cs.concert_date,
                cs.start_time,
                COALESCE(cs.venue_name, c.venue_name)
                    AS venue
            FROM concert_sessions cs
            JOIN concerts c
                ON cs.concert_id = c.concert_id
            JOIN concert_artists ca
                ON ca.concert_artist_id = (
                    SELECT MIN(ca2.concert_artist_id)
                    FROM concert_artists ca2
                    JOIN favorites f
                        ON ca2.artist_id = f.artist_id
                    WHERE ca2.concert_id = c.concert_id
                      AND f.member_id = :memberId
                )
            LEFT JOIN artists a
                ON ca.artist_id = a.artist_id
            """
                + UPCOMING_CONDITION
                + """
            ORDER BY cs.concert_date,
                     cs.start_time IS NULL,
                     cs.start_time,
                     cs.session_id
            LIMIT 5
            """;

        return jdbc.query(
                sql,
                params(memberId),

                (rs, n) ->
                        new ArchiveResponse.UpcomingConcert(

                                rs.getInt("concert_id"),

                                rs.getInt("session_id"),

                                rs.getString("title"),

                                rs.getString("artist_name"),

                                rs.getString("artist_image_url"),

                                rs.getObject(
                                        "concert_date",
                                        LocalDate.class
                                ),

                                rs.getObject(
                                        "start_time",
                                        LocalTime.class
                                ),

                                rs.getString("venue")
                        )
        );
    }


    // 6. 예정 예매 목록
    public List<ArchiveResponse.UpcomingTicket>
    findUpcomingTickets(Long memberId) {

        String sql = """
            SELECT
                ts.ticket_sale_id,
                ts.concert_id,
                ts.session_id,
                c.name AS title,
                COALESCE(a.name, ca.artist_name)
                    AS artist_name,
                a.image_url AS artist_image_url,
                ts.sale_type,
                ts.start_at,
                ts.sale_url
            FROM ticket_sales ts
            JOIN concerts c
                ON ts.concert_id = c.concert_id
            LEFT JOIN concert_sessions cs
                ON ts.session_id = cs.session_id
                AND cs.concert_id = c.concert_id
            JOIN concert_artists ca
                ON ca.concert_artist_id = (
                    SELECT MIN(ca2.concert_artist_id)
                    FROM concert_artists ca2
                    JOIN favorites f
                        ON ca2.artist_id = f.artist_id
                    WHERE ca2.concert_id = c.concert_id
                      AND f.member_id = :memberId
                )
            LEFT JOIN artists a
                ON ca.artist_id = a.artist_id
            WHERE ts.start_at >= :now
              AND ts.status NOT IN (
                'CANCELLED', 'CANCELED',
                'POSTPONED', 'COMPLETED', 'ENDED'
              )
              AND c.status NOT IN (
                'CANCELLED', 'CANCELED',
                'POSTPONED', 'COMPLETED', 'ENDED'
              )
              AND (
                ts.session_id IS NULL
                OR cs.status NOT IN (
                    'CANCELLED', 'CANCELED',
                    'POSTPONED', 'COMPLETED', 'ENDED'
                )
              )
            ORDER BY ts.start_at, ts.ticket_sale_id
            LIMIT 5
            """;

        return jdbc.query(
                sql,
                params(memberId),

                (rs, n) ->
                        new ArchiveResponse.UpcomingTicket(

                                rs.getInt("ticket_sale_id"),

                                rs.getInt("concert_id"),

                                rs.getObject(
                                        "session_id",
                                        Integer.class
                                ),

                                rs.getString("title"),

                                rs.getString("artist_name"),

                                rs.getString("artist_image_url"),

                                rs.getString("sale_type"),

                                rs.getObject(
                                        "start_at",
                                        LocalDateTime.class
                                ),

                                rs.getString("sale_url")
                        )
        );
    }


    // 공연 회차 조회 결과
    public record ConcertTarget(

            Integer concertId,

            String title,

            String imageUrl,

            LocalDate concertDate

    ) {}


    // 7. 개인 기록과 연결된 공연 정보
    public List<ConcertTarget>
    findConcertTargets(Review review) {

        return jdbc.query("""
            SELECT DISTINCT
                c.concert_id,
                c.name,
                c.image_url,
                cs.concert_date
            FROM review_sessions rs
            JOIN concert_sessions cs
                ON rs.session_id = cs.session_id
            JOIN concerts c
                ON cs.concert_id = c.concert_id
            WHERE rs.review_id = :reviewId
            ORDER BY cs.concert_date, c.concert_id
            """,
                new MapSqlParameterSource(
                        "reviewId",
                        review.getReviewId()
                ),

                (rs, n) -> new ConcertTarget(

                        rs.getInt("concert_id"),

                        rs.getString("name"),

                        rs.getString("image_url"),

                        rs.getObject(
                                "concert_date",
                                LocalDate.class
                        )
                )
        );
    }


    // 8. 공연의 아티스트 이름 조회
    public List<String> findConcertArtists(
            Integer concertId
    ) {

        return jdbc.query("""
            SELECT DISTINCT
                COALESCE(a.name, ca.artist_name)
                    AS artist_name
            FROM concert_artists ca
            LEFT JOIN artists a
                ON ca.artist_id = a.artist_id
            WHERE ca.concert_id = :concertId
            """,
                        new MapSqlParameterSource(
                                "concertId", concertId
                        ),

                        (rs, n) ->
                                rs.getString("artist_name")
                ).stream()
                .filter(Objects::nonNull)
                .toList();
    }


    // 음악 대상 정보
    public record MusicTarget(

            String title,

            String imageUrl,

            List<String> artistNames

    ) {}


    // 9. 앨범 정보 조회
    public MusicTarget findAlbum(String albumId) {

        List<MusicTarget> rows = jdbc.query("""
            SELECT name, image_url, artist_credits
            FROM albums
            WHERE album_id = :id
            """,
                new MapSqlParameterSource(
                        "id", albumId
                ),

                (rs, n) -> new MusicTarget(

                        rs.getString("name"),

                        rs.getString("image_url"),

                        parseArtistNames(
                                rs.getString("artist_credits")
                        )
                )
        );

        return rows.isEmpty() ? null : rows.get(0);
    }


    // 10. 곡 정보 조회
    public MusicTarget findSong(String songId) {

        List<MusicTarget> rows = jdbc.query("""
            SELECT name, image_url, artist_credits
            FROM songs
            WHERE song_id = :id
            """,
                new MapSqlParameterSource(
                        "id", songId
                ),

                (rs, n) -> new MusicTarget(

                        rs.getString("name"),

                        rs.getString("image_url"),

                        parseArtistNames(
                                rs.getString("artist_credits")
                        )
                )
        );

        return rows.isEmpty() ? null : rows.get(0);
    }


    // 11. 관련 곡 이름 조회
    public List<String> findRelatedSongNames(
            Integer reviewId
    ) {

        return jdbc.query("""
            SELECT DISTINCT
                COALESCE(
                    s.name,
                    at.title,
                    st.original_title
                ) AS song_name,
                s.korean_name
            FROM review_song_reviews sr
            LEFT JOIN songs s
                ON sr.song_id = s.song_id
            LEFT JOIN album_tracks at
                ON sr.track_id = at.track_id
            LEFT JOIN setlist_tracks st
                ON sr.setlist_track_id =
                    st.setlist_track_id
            WHERE sr.review_id = :reviewId
            """,
                        new MapSqlParameterSource(
                                "reviewId", reviewId
                        ),

                        (rs, n) -> Arrays.asList(
                                rs.getString("song_name"),
                                rs.getString("korean_name")
                        )
                ).stream()
                .flatMap(List::stream)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }


    // 독립적인 곡의 한글 이름 조회
    public String findSongKoreanName(String songId) {

        List<String> rows = jdbc.query("""
            SELECT korean_name
            FROM songs
            WHERE song_id = :id
            """,
                new MapSqlParameterSource("id", songId),
                (rs, n) -> rs.getString("korean_name")
        );

        return rows.isEmpty() ? null : rows.get(0);
    }


    // JSON 형식의 아티스트 정보에서 이름 추출
    private List<String> parseArtistNames(
            String json
    ) {

        if (json == null || json.isBlank()) {
            return List.of();
        }

        JsonNode root = jsonMapper.readTree(json);

        // 일부 H2 JSON 저장 형식 대응
        if (root.isTextual()) {
            root = jsonMapper.readTree(root.asText());
        }

        Set<String> names = new LinkedHashSet<>();

        if (root.isArray()) {

            for (JsonNode credit : root) {

                JsonNode creditedName =
                        credit.path("name");

                JsonNode artistName =
                        credit.path("artist")
                                .path("name");

                if (creditedName.isTextual()) {
                    names.add(creditedName.asText());
                }

                if (artistName.isTextual()) {
                    names.add(artistName.asText());
                }
            }
        }

        return new ArrayList<>(names);
    }


    // 공통 집계 처리
    private long count(
            String sql,
            MapSqlParameterSource parameters
    ) {

        Long result = jdbc.queryForObject(
                sql,
                parameters,
                Long.class
        );

        return result == null ? 0L : result;
    }


    // SQL에 전달할 공통 데이터
    private MapSqlParameterSource params(
            Long memberId
    ) {

        LocalDateTime now = LocalDateTime.now(
                ZoneId.of("Asia/Seoul")
        );

        return new MapSqlParameterSource()

                .addValue("memberId", memberId)

                .addValue("today", now.toLocalDate())

                .addValue(
                        "currentTime",
                        now.toLocalTime()
                )

                .addValue("now", now);
    }
}