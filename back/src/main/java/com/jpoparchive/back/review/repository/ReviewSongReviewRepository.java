package com.jpoparchive.back.review.repository;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;

import lombok.RequiredArgsConstructor;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;


@Repository
@RequiredArgsConstructor
public class ReviewSongReviewRepository {

    private final NamedParameterJdbcTemplate jdbc;


    // 곡별 감상 저장 대상 정보
    public record TrackTarget(
            String songId,
            String trackId,
            Integer setlistTrackId
    ) {}


    // 앨범 수록곡 소속 검증 및 곡 정보 조회
    public TrackTarget getAlbumTrack(
            String albumId,
            String releaseId,
            String trackId
    ) {

        String sql = """
                SELECT
                    t.song_id,
                    t.track_id
                FROM album_tracks t
                JOIN album_releases ar
                    ON t.release_id = ar.release_id
                WHERE ar.album_id = :albumId
                  AND t.track_id = :trackId
                  AND (
                      :releaseId IS NULL
                      OR t.release_id = :releaseId
                  )
                """;

        MapSqlParameterSource params =
                new MapSqlParameterSource()
                        .addValue("albumId", albumId)
                        .addValue("releaseId", releaseId)
                        .addValue("trackId", trackId);

        List<TrackTarget> result = jdbc.query(
                sql,
                params,
                (rs, rowNum) -> new TrackTarget(
                        rs.getString("song_id"),
                        rs.getString("track_id"),
                        null
                )
        );

        return requireTrack(result);
    }


    // 공연 회차 및 셋리스트 곡 소속 검증
    public TrackTarget getSetlistTrack(
            Integer sessionId,
            Integer setlistTrackId
    ) {

        String sql = """
                SELECT
                    st.song_id,
                    st.setlist_track_id
                FROM setlist_tracks st
                JOIN setlists s
                    ON st.setlist_id = s.setlist_id
                WHERE s.session_id = :sessionId
                  AND st.setlist_track_id = :setlistTrackId
                  
                FOR UPDATE
                """;

        MapSqlParameterSource params =
                new MapSqlParameterSource()
                        .addValue("sessionId", sessionId)
                        .addValue(
                                "setlistTrackId",
                                setlistTrackId
                        );

        List<TrackTarget> result = jdbc.query(
                sql,
                params,
                (rs, rowNum) -> new TrackTarget(
                        rs.getString("song_id"),
                        null,
                        rs.getInt("setlist_track_id")
                )
        );

        return requireTrack(result);
    }


    // 곡별 감상 저장
    public void save(
            Integer reviewId,
            String blockId,
            TrackTarget target,
            String content
    ) {

        String sql = """
                INSERT INTO review_song_reviews (
                    review_id,
                    block_id,
                    song_id,
                    setlist_track_id,
                    track_id,
                    content
                )
                VALUES (
                    :reviewId,
                    :blockId,
                    :songId,
                    :setlistTrackId,
                    :trackId,
                    :content
                )
                """;

        MapSqlParameterSource params =
                new MapSqlParameterSource()
                        .addValue("reviewId", reviewId)
                        .addValue("blockId", blockId)
                        .addValue("songId", target.songId())
                        .addValue(
                                "setlistTrackId",
                                target.setlistTrackId()
                        )
                        .addValue("trackId", target.trackId())
                        .addValue("content", content);

        jdbc.update(sql, params);
    }


    // 후기의 기존 곡별 감상 삭제
    public void deleteAll(Integer reviewId) {

        String sql = """
                DELETE FROM review_song_reviews
                WHERE review_id = :reviewId
                """;

        jdbc.update(
                sql,
                new MapSqlParameterSource(
                        "reviewId",
                        reviewId
                )
        );
    }


    // 유효한 곡별 감상 대상인지 확인
    private TrackTarget requireTrack(
            List<TrackTarget> result
    ) {

        if (result.size() != 1) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }

        return result.get(0);
    }
}