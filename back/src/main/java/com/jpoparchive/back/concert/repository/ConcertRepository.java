package com.jpoparchive.back.concert.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class ConcertRepository {

    private final JdbcTemplate jdbc;

    // 공연 기본 정보
    public record ConcertRow(
            Long concertId,
            String title,
            String venue,
            String region,
            String imageUrl,
            String status,
            LocalDate concertDate
    ) {}

    // 공연 출연 아티스트
    public record ArtistRow(
            String artistId,
            String name,
            String imageUrl
    ) {}

    // 공연 회차
    public record SessionRow(
            Long sessionId,
            LocalDate concertDate,
            LocalTime startTime,
            String venue,
            String region,
            String country,
            String status
    ) {}

    // 공연 기본 정보 매핑
    private static final RowMapper<ConcertRow> CONCERT_MAPPER =
            (rs, n) -> new ConcertRow(
                    rs.getLong("concert_id"),
                    rs.getString("name"),
                    rs.getString("venue_name"),
                    rs.getString("region"),
                    rs.getString("image_url"),
                    rs.getString("status"),
                    rs.getObject("concert_date", LocalDate.class)
            );

    // 아티스트별 예정 및 지난 공연 조회
    public List<ConcertRow> findArtistConcerts(
            String artistId,
            boolean upcoming,
            int limit,
            long offset
    ) {
        String aggregate = upcoming ? "MIN" : "MAX";
        String comparison = upcoming ? ">=" : "<";
        String direction = upcoming ? "ASC" : "DESC";

        String sql = """
                SELECT
                    c.concert_id,
                    c.name,
                    c.venue_name,
                    c.region,
                    c.image_url,
                    c.status,
                    s.concert_date
                FROM concerts c
                JOIN (
                    SELECT
                        concert_id,
                        %s(concert_date) AS concert_date
                    FROM concert_sessions
                    WHERE concert_date %s ?
                    GROUP BY concert_id
                ) s ON s.concert_id = c.concert_id
                WHERE EXISTS (
                    SELECT 1
                    FROM concert_artists ca
                    WHERE ca.concert_id = c.concert_id
                      AND ca.artist_id = ?
                )
                ORDER BY s.concert_date %s,
                         c.concert_id ASC
                LIMIT ? OFFSET ?
                """.formatted(
                aggregate,
                comparison,
                direction
        );

        return jdbc.query(
                sql,
                CONCERT_MAPPER,
                LocalDate.now(),
                artistId,
                limit,
                offset
        );
    }

    // 개별 공연 기본 정보 조회
    public Optional<ConcertRow> findConcert(
            Long concertId
    ) {
        return jdbc.query("""
                SELECT
                    c.concert_id,
                    c.name,
                    c.venue_name,
                    c.region,
                    c.image_url,
                    c.status,
                    COALESCE(
                        (
                            SELECT MIN(cs.concert_date)
                            FROM concert_sessions cs
                            WHERE cs.concert_id = c.concert_id
                        ),
                        c.period_start
                    ) AS concert_date
                FROM concerts c
                WHERE c.concert_id = ?
                """,
                CONCERT_MAPPER,
                concertId
        ).stream().findFirst();
    }

    // 공연 출연 아티스트 조회
    public List<ArtistRow> findArtists(
            Long concertId
    ) {
        return jdbc.query("""
                SELECT
                    ca.artist_id,
                    COALESCE(a.name, ca.artist_name) AS name,
                    a.image_url
                FROM concert_artists ca
                LEFT JOIN artists a
                    ON ca.artist_id = a.artist_id
                WHERE ca.concert_id = ?
                ORDER BY ca.concert_artist_id
                """,
                (rs, n) -> new ArtistRow(
                        rs.getString("artist_id"),
                        rs.getString("name"),
                        rs.getString("image_url")
                ),
                concertId
        );
    }

    // 공연 전체 회차 조회
    public List<SessionRow> findSessions(
            Long concertId
    ) {
        return jdbc.query("""
                SELECT
                    session_id,
                    concert_date,
                    start_time,
                    venue_name,
                    region,
                    country,
                    status
                FROM concert_sessions
                WHERE concert_id = ?
                ORDER BY concert_date,
                         start_time,
                         session_id
                """,
                (rs, n) -> new SessionRow(
                        rs.getLong("session_id"),
                        rs.getObject(
                                "concert_date",
                                LocalDate.class
                        ),
                        rs.getObject(
                                "start_time",
                                LocalTime.class
                        ),
                        rs.getString("venue_name"),
                        rs.getString("region"),
                        rs.getString("country"),
                        rs.getString("status")
                ),
                concertId
        );
    }

    // 아티스트별 공연 개수 조회
    public int countArtistConcerts(
            String artistId,
            boolean upcoming
    ) {
        String comparison = upcoming ? ">=" : "<";

        String sql = """
            SELECT COUNT(DISTINCT c.concert_id)
            FROM concerts c
            JOIN concert_sessions cs
                ON cs.concert_id = c.concert_id
            WHERE cs.concert_date %s ?
              AND EXISTS (
                  SELECT 1
                  FROM concert_artists ca
                  WHERE ca.concert_id = c.concert_id
                    AND ca.artist_id = ?
              )
            """.formatted(comparison);

        Integer count = jdbc.queryForObject(
                sql,
                Integer.class,
                LocalDate.now(),
                artistId
        );

        return count == null ? 0 : count;
    }
}