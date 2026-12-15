package com.jpoparchive.back.music.search;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.Collectors;

@Component
public class LuceneQueryBuilder {

    private static final int ARTIST_BOOST = 3;
    private static final int COUNTRY_BOOST = 3;

    // 단일 검색어 쿼리 생성
    public String build(String type, String query) {
        return build(type, Set.of(new SearchCandidate(query, null)));
    }

    // 복수 검색어 OR 쿼리 생성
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

        String query = keywords.stream()
                .map(candidate -> buildCondition(field, candidate))
                .distinct()
                .sorted()
                .collect(Collectors.joining(" OR "));

        return applyCountryBoost(type, "(" + query + ")");
    }

    // 개별 검색 조건 생성
    private String buildCondition(
            String field,
            SearchCandidate candidate
    ) {
        String condition = field + ":\""
                + escape(candidate.keyword()) + "\"";

        if (!"recording".equals(field)
                || candidate.artistName() == null) {
            return condition;
        }

        return "(" + condition + " OR ("
                + condition + " AND artist:\""
                + escape(candidate.artistName()) + "\")^"
                + ARTIST_BOOST + ")";
    }

    // 일본 관련 검색 결과 가중치 적용
    private String applyCountryBoost(String type, String query) {
        if ("artist".equals(type) || "recording".equals(type)) {
            return query + " AND (country:JP^"
                    + COUNTRY_BOOST + " OR *:*)";
        }

        return query;
    }

    // Lucene 특수문자 이스케이프
    private String escape(String keyword) {
        return keyword.replace("\\", "\\\\")
                .replace("\"", "\\\"");
    }
}