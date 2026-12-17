package com.jpoparchive.back.music.search;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

// 백엔드 충돌오류로 기존 (import org.springframework.context.annotation.DependsOn;) 삭제후 추가 2줄
import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization;
import org.springframework.beans.factory.annotation.Value;

@Slf4j
@Component
@RequiredArgsConstructor
@DependsOnDatabaseInitialization
public class SearchDataProvider {

    private final JdbcTemplate jdbcTemplate;
    private final SearchQueryNormalizer normalizer;

    @Value("${spring.flyway.enabled:true}")
    private boolean flywayEnabled;

    private volatile SearchIndex searchIndex =
            new SearchIndex(Map.of(), Map.of());

    private record SearchIndex(
            Map<String, List<SearchAssistName>> byType,
            Map<String, Map<String, List<SearchAssistName>>> byName
    ) {
    }

    // 검색 보조 데이터 로딩 및 인덱스 구축
    @PostConstruct
    public void load() {
        if (!flywayEnabled) {
            log.info("개발 환경: 검색 보조 데이터 로딩 생략");
            return;
        }
        List<SearchAssistName> data = jdbcTemplate.query("""
                SELECT target_type,
                       original_name,
                       korean_name,
                       search_name,
                       alias_name,
                       related_artist_name
                FROM search_assist_names
                """,
                (rs, rowNum) -> new SearchAssistName(
                        rs.getString("target_type"),
                        rs.getString("original_name"),
                        rs.getString("korean_name"),
                        normalizer.normalizeForMatch(rs.getString("search_name")),
                        rs.getString("alias_name"),
                        rs.getString("related_artist_name")
                )
        );

        Map<String, List<SearchAssistName>> byType = data.stream()
                .collect(Collectors.groupingBy(
                        SearchAssistName::targetType,
                        Collectors.toUnmodifiableList()
                ));

        Map<String, Map<String, List<SearchAssistName>>> byName =
                data.stream()
                        .collect(Collectors.groupingBy(
                                SearchAssistName::targetType,
                                Collectors.groupingBy(
                                        SearchAssistName::searchName,
                                        Collectors.toUnmodifiableList()
                                )
                        ));

        searchIndex = new SearchIndex(byType, byName);

        log.info("검색 보조 데이터 로딩 완료: {}건", data.size());
    }

    // 검색 유형별 데이터 조회
    public List<SearchAssistName> getSearchData(String targetType) {
        return searchIndex.byType()
                .getOrDefault(targetType, List.of());
    }

    // 완전 일치 데이터 조회
    public List<SearchAssistName> findExact(
            String targetType,
            String searchName
    ) {
        return searchIndex.byName()
                .getOrDefault(targetType, Map.of())
                .getOrDefault(searchName, List.of());
    }
}