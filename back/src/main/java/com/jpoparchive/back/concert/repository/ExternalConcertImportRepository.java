package com.jpoparchive.back.concert.repository;

import com.jpoparchive.back.concert.dto
        .ExternalConcertImportResponse;

import lombok.RequiredArgsConstructor;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;

import com.jpoparchive.back.concert.dto.ConcertResponse;

import org.springframework.jdbc.core.PreparedStatementSetter;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;

import com.jpoparchive.back.concert.dto.SetlistResponse;
import tools.jackson.databind.ObjectMapper;
import java.util.List;

// 외부 공연 데이터 저장 및 조회
@Repository
@RequiredArgsConstructor
public class ExternalConcertImportRepository {

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;

    // 이미 등록된 외부 공연 조회
    public Optional<ExternalConcertImportResponse>
    findImportedConcert(String setlistId) {

        return jdbc.query("""
                SELECT
                    cs.concert_id,
                    cs.session_id,
                    s.setlist_id
                FROM setlists s
                JOIN concert_sessions cs
                    ON s.session_id = cs.session_id
                WHERE s.setlist_id = ?
                """,

                (rs, rowNum) ->
                        new ExternalConcertImportResponse(
                                rs.getInt("concert_id"),
                                rs.getInt("session_id"),
                                rs.getString("setlist_id")
                        ),

                setlistId

        ).stream().findFirst();
    }

    // INSERT 실행 및 자동 생성된 PK 반환
    private Integer insertAndGetId(
            String sql,
            PreparedStatementSetter setter
    ) {

        KeyHolder keyHolder = new GeneratedKeyHolder();

        int affectedRows = jdbc.update(

                connection -> {

                    PreparedStatement ps =
                            connection.prepareStatement(
                                    sql,
                                    Statement.RETURN_GENERATED_KEYS
                            );

                    setter.setValues(ps);

                    return ps;
                },

                keyHolder
        );

        Number key = keyHolder.getKey();

        if (affectedRows != 1 || key == null) {

            throw new IllegalStateException(
                    "공연 데이터 저장에 실패했습니다."
            );
        }

        return Math.toIntExact(key.longValue());
    }

    // 신규 공연 정보 저장
    public Integer insertConcert(
            ConcertResponse concert,
            String tourName
    ) {

        return insertAndGetId("""
            INSERT INTO concerts (
                name,
                tour_name,
                period_start,
                period_end,
                venue_name,
                region,
                image_url,
                status,
                protected_fields
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, '[]')
            """,

                ps -> {

                    ps.setString(1, concert.title());
                    ps.setString(2, tourName);

                    ps.setDate(3,
                            Date.valueOf(concert.concertDate()));

                    ps.setDate(4,
                            Date.valueOf(concert.concertDate()));

                    ps.setString(5, concert.venue());
                    ps.setString(6, concert.city());
                    ps.setString(7, concert.imageUrl());
                    ps.setString(8, concert.status());
                }
        );
    }

    // 신규 공연 회차 저장
    public Integer insertSession(
            Integer concertId,
            ConcertResponse concert,
            String externalVenueId
    ) {

        return insertAndGetId("""
            INSERT INTO concert_sessions (
                concert_id,
                concert_date,
                venue_name,
                region,
                country,
                external_venue_id,
                status,
                protected_fields
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, '[]')
            """,

                ps -> {

                    ps.setInt(1, concertId);

                    ps.setDate(2,
                            Date.valueOf(concert.concertDate()));

                    ps.setString(3, concert.venue());
                    ps.setString(4, concert.city());
                    ps.setString(5, concert.countryCode());
                    ps.setString(6, externalVenueId);
                    ps.setString(7, concert.status());
                }
        );
    }

    // 공연과 아티스트 연결
    public void insertConcertArtist(
            Integer concertId,
            String artistId,
            String artistName
    ) {

        jdbc.update("""
            INSERT INTO concert_artists (
                concert_id,
                artist_id,
                artist_name,
                link_status
            )
            VALUES (?, ?, ?, ?)
            """,

                concertId,
                artistId,
                artistName,
                "LINKED"
        );
    }

    // 외부 공연 데이터 출처 저장
    public void insertConcertSource(
            Integer concertId,
            String setlistId,
            String sourceUrl
    ) {

        jdbc.update("""
            INSERT INTO concert_sources (
                concert_id,
                source_name,
                external_notice_id,
                original_url,
                first_collected_at,
                last_collected_at
            )
            VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP,
                                 CURRENT_TIMESTAMP)
            """,

                concertId,
                "setlist.fm",
                setlistId,
                sourceUrl
        );
    }

    // 외부 세트리스트 저장
    public void insertSetlist(
            Integer sessionId,
            SetlistResponse.Setlist setlist
    ) {

        List<SetlistResponse.ConcertSet> sections =
                setlist.sets() == null
                        || setlist.sets().set() == null

                        ? List.of()
                        : setlist.sets().set();

        jdbc.update("""
            INSERT INTO setlists (
                setlist_id,
                session_id,
                artist_id,
                version_id,
                source_url,
                sections
            )
            VALUES (?, ?, ?, ?, ?, ?)
            """,

                setlist.id(),
                sessionId,
                setlist.artist().mbid(),
                setlist.versionId(),
                setlist.url(),
                objectMapper.writeValueAsString(sections)
        );
    }

    // 세트리스트 개별 곡 저장
    public void insertSetlistTracks(
            SetlistResponse.Setlist setlist
    ) {

        if (setlist.sets() == null
                || setlist.sets().set() == null) {

            return;
        }

        int sectionOrder = 1;
        int playOrder = 1;

        for (SetlistResponse.ConcertSet section
                : setlist.sets().set()) {

            if (section.song() != null) {

                for (SetlistResponse.Song song
                        : section.song()) {

                    jdbc.update("""
                        INSERT INTO setlist_tracks (
                            setlist_id,
                            section_order,
                            play_order,
                            original_title,
                            original_artist,
                            collaborators,
                            extra_info
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                        """,

                            setlist.id(),
                            sectionOrder,
                            playOrder++,
                            song.name(),

                            song.cover() != null
                                    ? song.cover().name()
                                    : null,

                            objectMapper.writeValueAsString(
                                    song.with() == null
                                            ? List.of()
                                            : List.of(song.with())
                            ),

                            song.info()
                    );
                }
            }

            sectionOrder++;
        }
    }

    // -------------------------------------------------------------------


    // 미연결 곡이 존재하는 세트리스트 목록 조회
    public List<String> findUnmatchedSetlistIds() {

        return jdbc.queryForList("""
            SELECT DISTINCT setlist_id

            FROM setlist_tracks

            WHERE song_id IS NULL

              AND original_artist IS NULL

            ORDER BY setlist_id
            """,

                String.class
        );
    }

    // 미연결 세트리스트 곡 정보
    public record UnmatchedTrack(

            Integer trackId,

            String title,

            String artistId,

            String artistName

    ) {}

    // Recording MBID가 연결되지 않은 곡 조회
    public List<UnmatchedTrack> findUnmatchedTracks(
            String setlistId
    ) {

        return jdbc.query("""
            SELECT
                st.setlist_track_id,
                st.original_title,
                s.artist_id,
                a.name AS artist_name

            FROM setlist_tracks st

            JOIN setlists s
                ON st.setlist_id = s.setlist_id

            JOIN artists a
                ON s.artist_id = a.artist_id

            WHERE st.setlist_id = ?

              AND st.song_id IS NULL

              AND st.original_artist IS NULL

            ORDER BY st.play_order
            """,

                (rs, rowNum) ->
                        new UnmatchedTrack(

                                rs.getInt("setlist_track_id"),

                                rs.getString("original_title"),

                                rs.getString("artist_id"),

                                rs.getString("artist_name")
                        ),

                setlistId
        );
    }

    // 세트리스트 곡 연결 및 기존 곡별 감상 동기화
    @Transactional
    public int linkSetlistTrack(

            Integer trackId,

            String songId,

            String artistId

    ) {

        // 1. 세트리스트 곡 MBID 연결
        int updated = jdbc.update("""
            UPDATE setlist_tracks

            SET song_id = ?,
                matching_artist_id = ?

            WHERE setlist_track_id = ?

              AND song_id IS NULL
            """,

                songId,

                artistId,

                trackId
        );


        // 2. 실제로 연결된 경우 기존 곡별 감상도 갱신
        if (updated > 0) {

            jdbc.update("""
                UPDATE review_song_reviews

                SET song_id = ?

                WHERE setlist_track_id = ?

                  AND song_id IS NULL
                """,

                    songId,

                    trackId
            );
        }


        return updated;
    }

    // 기존 세트리스트 곡 매칭 정보
    public record LinkedTrack(
            String title,
            String songId
    ) {}

    // 동일 아티스트의 기존 곡 매칭 결과 조회
    public List<LinkedTrack> findLinkedTracks(
            String artistId
    ) {
        return jdbc.query("""
        SELECT DISTINCT
            st.original_title,
            st.song_id
        FROM setlist_tracks st
        JOIN setlists s
            ON st.setlist_id = s.setlist_id
        WHERE s.artist_id = ?
          AND st.matching_artist_id = ?
          AND st.song_id IS NOT NULL
          AND st.original_artist IS NULL
        """,

                (rs, rowNum) -> new LinkedTrack(
                        rs.getString("original_title"),
                        rs.getString("song_id")
                ),

                artistId,
                artistId
        );
    }
}