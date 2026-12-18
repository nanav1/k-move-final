package com.jpoparchive.back.review.repository;

import com.jpoparchive.back.review.entity.ReviewType;

import lombok.RequiredArgsConstructor;

import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class RelatedReviewRepository {

    private final NamedParameterJdbcTemplate jdbc;


    // 관련 후기 검색 결과
    public record Hit(

            Integer reviewId,
            String blockId,
            String blockContent,
            String albumId,
            String albumTitle,
            Integer concertId,
            String concertTitle

    ) {}


    // 공연·앨범·곡 관련 기록 조회
    public List<Hit> findRelated(
            ReviewType type,
            Object targetId,
            long viewerId,
            boolean mine,
            boolean includeSongBlocks
    ) {

        // SQL에 전달할 데이터
        MapSqlParameterSource params =
                new MapSqlParameterSource()
                        .addValue("targetId", targetId)
                        .addValue("viewerId", viewerId);

        // 내 기록 또는 다른 사람의 공개 기록
        String permission = mine
                ? " AND r.member_id = :viewerId "
                : """
                   AND r.is_public = TRUE
                   AND r.member_id <> :viewerId
                   """;

        String sql = switch (type) {

            // 공연별 후기 조회
            case CONCERT -> """
                SELECT DISTINCT
                       r.review_id,
                       NULL AS block_id,
                       NULL AS block_content,
                       NULL AS album_id,
                       NULL AS album_title,
                       NULL AS concert_id,
                       NULL AS concert_title
                FROM reviews r
                JOIN review_sessions rs
                    ON r.review_id = rs.review_id
                JOIN concert_sessions cs
                    ON rs.session_id = cs.session_id
                WHERE cs.concert_id = :targetId
                  AND r.review_type = 'CONCERT'
                """;

            // 앨범별 감상 조회
            case ALBUM -> """
                SELECT r.review_id,
                       NULL AS block_id,
                       NULL AS block_content,
                       NULL AS album_id,
                       NULL AS album_title,
                       NULL AS concert_id,
                       NULL AS concert_title
                FROM reviews r
                WHERE r.album_id = :targetId
                  AND r.review_type = 'ALBUM'
                """;

            // 독립적인 곡 감상 조회
            case SONG -> """
                SELECT r.review_id,
                       NULL AS block_id,
                       NULL AS block_content,
                       NULL AS album_id,
                       NULL AS album_title,
                       NULL AS concert_id,
                       NULL AS concert_title
                FROM reviews r
                WHERE r.song_id = :targetId
                  AND r.review_type = 'SONG'
                """;
        };

        List<Hit> result = new ArrayList<>(
                queryHits(sql + permission, params)
        );


        // 공연 및 앨범에 포함된 곡별 감상 추가
        if (type == ReviewType.SONG
                && includeSongBlocks) {

            String blockSql = """
                SELECT
                    r.review_id,
                    sr.block_id,
                    sr.content AS block_content,
        
                    r.album_id,
                    a.name AS album_title,
        
                    c.concert_id,
                    c.name AS concert_title
        
                FROM review_song_reviews sr
        
                JOIN reviews r
                    ON sr.review_id = r.review_id
        
                LEFT JOIN albums a
                    ON r.album_id = a.album_id
        
                LEFT JOIN setlist_tracks st
                    ON sr.setlist_track_id = st.setlist_track_id
        
                LEFT JOIN setlists s
                    ON st.setlist_id = s.setlist_id
        
                LEFT JOIN concert_sessions cs
                    ON s.session_id = cs.session_id
        
                LEFT JOIN concerts c
                    ON cs.concert_id = c.concert_id
        
                    WHERE (
                        (r.review_type = 'CONCERT' AND st.song_id = :targetId)
                        OR
                        (r.review_type = 'ALBUM' AND sr.song_id = :targetId)
                    )
                """;

            result.addAll(
                    queryHits(
                            blockSql + permission,
                            params
                    )
            );
        }

        return result;
    }


    // SQL 결과를 Java 객체로 변환
    private List<Hit> queryHits(

            String sql,

            MapSqlParameterSource params

    ) {

        return jdbc.query(

                sql,

                params,

                (rs, n) -> new Hit(

                        rs.getInt("review_id"),

                        rs.getString("block_id"),

                        rs.getString("block_content"),

                        rs.getString("album_id"),

                        rs.getString("album_title"),

                        rs.getObject(
                                "concert_id",
                                Integer.class
                        ),

                        rs.getString("concert_title")
                )
        );
    }


    // 후기별 좋아요 수 집계
    public Map<Integer, Long> getLikeCounts(
            Collection<Integer> reviewIds
    ) {

        return countByReview(
                "review_likes",
                reviewIds
        );
    }


    // 후기별 댓글 수 집계
    public Map<Integer, Long> getCommentCounts(
            Collection<Integer> reviewIds
    ) {

        return countByReview(
                "comments",
                reviewIds
        );
    }


    // 후기 ID별 데이터 개수 조회
    private Map<Integer, Long> countByReview(
            String table,
            Collection<Integer> reviewIds
    ) {

        if (reviewIds.isEmpty()) {
            return Map.of();
        }

        String sql =
                "SELECT review_id, COUNT(*) AS total "
                        + "FROM " + table
                        + " WHERE review_id IN (:ids) "
                        + "GROUP BY review_id";

        Map<Integer, Long> result = new HashMap<>();

        jdbc.query(
                sql,
                new MapSqlParameterSource(
                        "ids", reviewIds
                ),
                rs -> {

                    result.put(
                            rs.getInt("review_id"),
                            rs.getLong("total")
                    );
                }
        );

        return result;
    }


    // H2 개발 환경의 테이블 생성 여부 확인
    public boolean tableReady(String table) {

        Boolean ready = jdbc.getJdbcTemplate()
                .execute(
                        (ConnectionCallback<Boolean>) connection -> {

                            // 실제 MySQL 환경에서는
                            // 누락된 테이블 오류를 숨기지 않음
                            if (!"H2".equalsIgnoreCase(
                                    connection.getMetaData()
                                            .getDatabaseProductName())) {

                                return true;
                            }

                            try (ResultSet rs =
                                         connection.getMetaData()
                                                 .getTables(
                                                         connection.getCatalog(),
                                                         connection.getSchema(),
                                                         null,
                                                         null
                                                 )) {

                                while (rs.next()) {

                                    if (table.equalsIgnoreCase(
                                            rs.getString("TABLE_NAME"))) {

                                        return true;
                                    }
                                }
                            }

                            return false;
                        }
                );

        return Boolean.TRUE.equals(ready);
    }
}