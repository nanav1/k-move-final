package com.jpoparchive.back.music.search;

import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.Locale;


@Component
public class SearchQueryNormalizer {

    // 정규화
    public String normalize(String keyword) {
        keyword = Normalizer.normalize(keyword, Normalizer.Form.NFKC);
        keyword = keyword.trim();
        keyword = keyword.toLowerCase(Locale.ROOT);
        keyword = keyword.replaceAll("\\s+", " ");

        return keyword;
    }
}