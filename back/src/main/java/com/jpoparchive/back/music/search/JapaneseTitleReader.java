package com.jpoparchive.back.music.search;

import com.atilika.kuromoji.ipadic.Token;
import com.atilika.kuromoji.ipadic.Tokenizer;
import com.ibm.icu.text.Transliterator;

import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

@Component
public class JapaneseTitleReader {

    private final Tokenizer tokenizer =
            new Tokenizer();

    private final Transliterator transliterator =
            Transliterator.getInstance(
                    "Hiragana-Katakana; Katakana-Latin"
            );

    private static final Pattern JAPANESE =
            Pattern.compile(
                    "[\\p{IsHan}\\p{IsHiragana}\\p{IsKatakana}]"
            );


    // 일본어 곡명을 로마자 검색 키로 변환
    public synchronized String toRomajiKey(String title) {

        if (title == null || title.isBlank()) {
            return "";
        }

        String normalized = Normalizer.normalize(
                title,
                Normalizer.Form.NFKC
        );

        StringBuilder reading = new StringBuilder();

        // 일본어 형태소 분석
        for (Token token : tokenizer.tokenize(normalized)) {

            String value = token.getReading();

            // 일본어가 아니거나 읽는 법을 모르는 경우
            if (!JAPANESE.matcher(token.getSurface()).find()
                    || value == null
                    || value.equals("*")) {

                reading.append(token.getSurface());

            } else {

                reading.append(value);
            }
        }

        // 가나를 로마자로 변환
        String romaji =
                transliterator.transliterate(
                        reading.toString()
                );

        return normalizeKey(romaji);
    }


    // 로마자 표기 통일
    public String normalizeKey(String title) {

        if (title == null || title.isBlank()) {
            return "";
        }

        // 읽는 법을 확보하지 못한 일본어가 남은 경우
        if (JAPANESE.matcher(title).find()) {
            return "";
        }

        return Normalizer.normalize(
                        title,
                        Normalizer.Form.NFKC
                )
                .toLowerCase(Locale.ROOT)
                .replace("ā", "aa")
                .replace("ī", "ii")
                .replace("ū", "uu")
                .replace("ē", "ee")
                .replace("ō", "ou")
                .replaceAll("[^a-z0-9]", "");
    }
}