package com.jpoparchive.back.music.search;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.TreeSet;

@Component
public class LuceneQueryBuilder {

    private static final int ARTIST_BOOST = 3;

    // 단일 검색어 쿼리 생성
    public String build(String type, String query) {
        return build(type, Set.of(new SearchCandidate(query, null)));
    }

    // 검색 쿼리 생성
    public String build(String type, Set<SearchCandidate> keywords) {
        String field = switch (type) {
            case "artist" -> "artist";
            case "release-group" -> "releasegroup";
            case "recording" -> "recording";
            default -> throw new BusinessException(ErrorCode.BAD_REQUEST);
        };

        if (keywords.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST);
        }

        Set<String> conditions = new TreeSet<>();
        Set<String> boostConditions = new TreeSet<>();

        for (SearchCandidate candidate : keywords) {
            String condition = field + ":\""
                    + escape(candidate.keyword()) + "\"";

            conditions.add(condition);

            if ("artist".equals(type)) {
                conditions.add(
                        "alias:\"" + escape(candidate.keyword()) + "\""
                );
            }

            if ("recording".equals(type)
                    && candidate.artistName() != null) {

                boostConditions.add(
                        "(" + condition + " AND artist:\""
                                + escape(candidate.artistName())
                                + "\")^" + ARTIST_BOOST
                );
            }
        }

        conditions.addAll(boostConditions);

        String query = "(" + String.join(" OR ", conditions) + ")";

        return query;
    }


    // Lucene 특수문자 이스케이프
    private String escape(String keyword) {
        return keyword.replace("\\", "\\\\")
                .replace("\"", "\\\"");
    }

    // 아티스트 MBID 기반 여러 곡 일괄 검색
    public String buildRecordingBatchQuery(
            Set<String> titles,
            String artistId
    ) {

        if (titles == null
                || titles.isEmpty()
                || artistId == null
                || artistId.isBlank()) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }

        Set<String> conditions = new TreeSet<>();

        // 곡명 및 별칭 검색 조건 생성
        for (String title : titles) {

            if (title == null || title.isBlank()) {
                continue;
            }

            String escaped = escape(title);

            conditions.add(
                    "recording:\"" + escaped + "\""
            );

            conditions.add(
                    "alias:\"" + escaped + "\""
            );
        }

        if (conditions.isEmpty()) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }

        // 곡명·별칭 OR 검색 및 아티스트 MBID 조건
        return "("
                + String.join(" OR ", conditions)
                + ") AND arid:\""
                + escape(artistId)
                + "\"";
    }
}