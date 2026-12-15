package com.jpoparchive.back.music.search;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class SearchKeywordExpander {

    private static final int MAX_KEYWORDS = 14;

    private static final Comparator<SearchAssistName> MATCH_ORDER =
            Comparator
                    .comparingInt((SearchAssistName data) ->
                            data.searchName().length())
                    .thenComparing(SearchAssistName::searchName)
                    .thenComparing(SearchAssistName::originalName)
                    .thenComparing(SearchAssistName::aliasName,
                            Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(SearchAssistName::relatedArtistName,
                            Comparator.nullsLast(Comparator.naturalOrder()));

    private final SearchDataProvider searchDataProvider;
    private final SearchQueryNormalizer normalizer;

    // 검색어 확장
    public Set<SearchCandidate> expand(String type, String query) {
        Set<SearchCandidate> keywords = new HashSet<>();

        keywords.add(new SearchCandidate(
                normalizer.normalize(query),
                null
        ));

        String targetType = switch (type) {
            case "artist" -> "ARTIST";
            case "recording" -> "SONG";
            default -> null;
        };

        if (targetType == null) {
            return keywords;
        }

        String normalizedQuery = normalizer.normalizeForMatch(query);

        if (normalizedQuery.isBlank()) {
            return keywords;
        }

        // 완전 일치 검색
        List<SearchAssistName> exactMatches = searchDataProvider
                .findExact(targetType, normalizedQuery)
                .stream()
                .sorted(MATCH_ORDER)
                .toList();

        if (!exactMatches.isEmpty()) {
            addMatches(keywords, exactMatches);
            return keywords;
        }

        if (normalizedQuery.length() < 2) {
            return keywords;
        }

        List<SearchAssistName> searchData =
                searchDataProvider.getSearchData(targetType);

        // 시작 부분 일치 검색
        List<SearchAssistName> prefixMatches = searchData.stream()
                .filter(data -> data.searchName()
                        .startsWith(normalizedQuery))
                .sorted(MATCH_ORDER)
                .toList();

        if (!prefixMatches.isEmpty()) {
            addMatches(keywords, prefixMatches);
            return keywords;
        }

        // 중간 부분 일치 검색
        List<SearchAssistName> partialMatches = searchData.stream()
                .filter(data -> data.searchName()
                        .contains(normalizedQuery))
                .sorted(MATCH_ORDER)
                .toList();

        addMatches(keywords, partialMatches);

        return keywords;
    }

    // 검색 후보 추가
    private void addMatches(
            Set<SearchCandidate> keywords,
            List<SearchAssistName> matches
    ) {
        for (SearchAssistName data : matches) {
            if (keywords.size() >= MAX_KEYWORDS) {
                break;
            }

            String artistName = "SONG".equals(data.targetType())
                    ? data.relatedArtistName()
                    : null;

            addKeyword(keywords, data.originalName(), artistName);
            addKeyword(keywords, data.aliasName(), artistName);
        }
    }

    // 중복 및 최대 검색어 수 제한
    private void addKeyword(
            Set<SearchCandidate> keywords,
            String keyword,
            String artistName
    ) {
        if (keyword == null || keyword.isBlank()
                || keywords.size() >= MAX_KEYWORDS) {
            return;
        }

        String normalizedArtist = artistName == null || artistName.isBlank()
                ? null
                : normalizer.normalize(artistName);

        keywords.add(new SearchCandidate(
                normalizer.normalize(keyword),
                normalizedArtist
        ));
    }
}