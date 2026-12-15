package com.jpoparchive.back.music.search;

import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.Locale;

@Component
public class SearchQueryNormalizer {

    // 일반 검색어 정규화
    public String normalize(String query) {
        return Normalizer.normalize(query, Normalizer.Form.NFKC)
                .toLowerCase(Locale.ROOT)
                .strip()
                .replaceAll("\\s+", " ");
    }

    // 검색 보조 데이터 매칭용 정규화
    public String normalizeForMatch(String query) {
        return normalize(query)
                .replaceAll("\\s+", "")
                .replace("。", "");
    }
}