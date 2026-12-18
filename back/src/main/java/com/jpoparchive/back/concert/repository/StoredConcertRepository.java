package com.jpoparchive.back.concert.repository;

import com.jpoparchive.back.concert.dto.SetlistResponse;
import com.jpoparchive.back.concert.dto.SetlistSongResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


// DB 공연 정보 조회
@Repository
@RequiredArgsConstructor
public class StoredConcertRepository {

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;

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