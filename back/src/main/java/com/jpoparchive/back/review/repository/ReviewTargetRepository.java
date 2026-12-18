package com.jpoparchive.back.review.repository;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;

import com.jpoparchive.back.concert.util.ConcertStatusResolver;
import java.time.LocalDate;

import lombok.RequiredArgsConstructor;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class ReviewTargetRepository {

    private final JdbcTemplate jdbc;


    // 공연 정보
    public record ConcertInfo(
            Integer concertId,
            String title,
            String venue,
            String imageUrl,
            String status
    ) {}

    // 앨범 정보
    public record AlbumInfo(
            String albumId,
            String title,
            String releaseDate,
            String type,
            String imageUrl
    ) {}

    // 곡 정보
    public record SongInfo(
            String songId,
            String title,
            String releaseDate,
            Integer durationMs,
            String imageUrl
    ) {}

    // 공연 회차 정보
    public record SessionInfo(
            Integer sessionId,
            String concertDate,
            int sessionNumber,
            String status,
            boolean confirmed
    ) {}


    // 공연 조회
    public ConcertInfo getConcert(Integer concertId) {

        return one(jdbc.query("""
                SELECT concert_id, name, venue_name,
                       image_url, status
                FROM concerts
                WHERE concert_id = ?
                """,
                (rs, n) -> new ConcertInfo(
                        rs.getInt("concert_id"),
                        rs.getString("name"),
                        rs.getString("venue_name"),
                        rs.getString("image_url"),
                        rs.getString("status")
                ),
                concertId
        ));
    }


    // 앨범 조회
    public AlbumInfo getAlbum(String albumId) {

        return one(jdbc.query("""
                SELECT album_id, name,
                       first_release_date,
                       album_type, image_url
                FROM albums
                WHERE album_id = ?
                """,
                (rs, n) -> new AlbumInfo(
                        rs.getString("album_id"),
                        rs.getString("name"),
                        rs.getString("first_release_date"),
                        rs.getString("album_type"),
                        rs.getString("image_url")
                ),
                albumId
        ));
    }


    // 곡 조회
    public SongInfo getSong(String songId) {

        return one(jdbc.query("""
                SELECT song_id, name,
                       first_release_date,
                       duration_ms, image_url
                FROM songs
                WHERE song_id = ?
                """,
                (rs, n) -> new SongInfo(
                        rs.getString("song_id"),
                        rs.getString("name"),
                        rs.getString("first_release_date"),
                        rs.getObject(
                                "duration_ms", Integer.class),
                        rs.getString("image_url")
                ),
                songId
        ));
    }


    // 공연 전체 회차 조회
    public List<SessionInfo> getSessions(
            Integer concertId
    ) {

        return jdbc.query("""
            SELECT session_id, concert_date,
                   start_time, status
            FROM concert_sessions
            WHERE concert_id = ?
            ORDER BY concert_date,
                     start_time, session_id
            """,
                (rs, n) -> {

                    LocalDate concertDate =
                            rs.getObject(
                                    "concert_date",
                                    LocalDate.class
                            );

                    String date =
                            rs.getString("concert_date");

                    String time =
                            rs.getString("start_time");

                    String status =
                            ConcertStatusResolver.resolveConcert(
                                    rs.getString("status"),
                                    concertDate,
                                    concertDate
                            );

                    return new SessionInfo(
                            rs.getInt("session_id"),
                            time == null
                                    ? date
                                    : date + "T" + time,
                            n + 1,
                            status,
                            true
                    );
                },
                concertId
        );
    }


    // 회차가 어느 공연에 속하는지 확인
    public Integer getConcertIdBySession(
            Integer sessionId
    ) {

        return one(jdbc.query("""
                SELECT concert_id
                FROM concert_sessions
                WHERE session_id = ?
                """,
                (rs, n) -> rs.getInt("concert_id"),
                sessionId
        ));
    }


    // 발매판이 해당 앨범에 속하는지 확인
    public void validateRelease(
            String albumId,
            String releaseId
    ) {

        Integer count = jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM album_releases
                WHERE album_id = ?
                  AND release_id = ?
                """,
                Integer.class,
                albumId,
                releaseId
        );

        if (count == null || count == 0) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST);
        }
    }


    // 조회 데이터가 없을 때 오류 처리
    private <T> T one(List<T> rows) {

        if (rows.isEmpty()) {
            throw new BusinessException(
                    ErrorCode.NOT_FOUND);
        }

        return rows.get(0);
    }
}