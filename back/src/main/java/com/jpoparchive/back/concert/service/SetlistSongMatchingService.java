package com.jpoparchive.back.concert.service;

import com.jpoparchive.back.music.search.SearchAssistName;
import com.jpoparchive.back.music.search.SearchDataProvider;
import com.jpoparchive.back.music.search.SearchQueryNormalizer;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;


// 세트리스트 곡 매칭
@Service
@RequiredArgsConstructor
public class SetlistSongMatchingService {

    private final SearchDataProvider searchDataProvider;

    private final SearchQueryNormalizer normalizer;


    // 세트리스트 곡명 기반 검색 후보 생성
    public Set<String> resolveTitles(
            String title,
            String artistName
    ) {

        Set<String> titles = new LinkedHashSet<>();


        // 곡명 검증
        if (title == null || title.isBlank()) {

            return titles;
        }


        // 원본 세트리스트 곡명 유지
        addTitle(titles, title);


        // 검색 보조 데이터 조회용 정규화
        String searchName =
                normalizer.normalizeForMatch(title);


        // SONG 유형에서 완전 일치하는 데이터 검색
        List<SearchAssistName> matches =
                searchDataProvider.findExact(
                        "SONG",
                        searchName
                );


        // 아티스트 일치 여부 확인
        for (SearchAssistName match : matches) {

            if (!matchesArtist(
                    artistName,
                    match.relatedArtistName()
            )) {

                continue;
            }


            // 원문 곡명 추가
            addTitle(
                    titles,
                    match.originalName()
            );


            // 한국어 곡명 추가
            addTitle(
                    titles,
                    match.koreanName()
            );


            // 별칭 추가
            addTitle(
                    titles,
                    match.aliasName()
            );
        }

        return titles;
    }


    // 아티스트 이름 비교
    private boolean matchesArtist(
            String artistName,
            String relatedArtistName
    ) {

        if (artistName == null
                || artistName.isBlank()
                || relatedArtistName == null
                || relatedArtistName.isBlank()) {

            return false;
        }

        return normalizer
                .normalizeForMatch(artistName)
                .equals(
                        normalizer.normalizeForMatch(
                                relatedArtistName
                        )
                );
    }


    // 유효한 검색 후보 추가
    private void addTitle(
            Set<String> titles,
            String title
    ) {

        if (title == null || title.isBlank()) {

            return;
        }

        titles.add(
                normalizer.normalize(title)
        );
    }
}