package com.jpoparchive.back.external.nol;

import org.jsoup.Jsoup;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class NolDetailParser {

    public List<String> extractLines(String html) {

        if (html == null || html.isBlank()) {
            return List.of();
        }

        var document = Jsoup.parse(html);

        document.select("br").append("\\n");

        String text = document.body()
                .wholeText()
                .replace("\\n", "\n")
                .replace('\u00a0', ' ');

        return text.lines()
                .map(String::trim)
                .filter(line -> !line.isBlank())
                .toList();
    }

    public String extractDateInfo(String html) {

        List<String> lines = extractLines(html);
        List<String> result = new ArrayList<>();

        boolean collecting = false;

        for (String line : lines) {

            int separator = line.indexOf(':');

            if (separator >= 0) {

                String label = normalizeLabel(
                        line.substring(0, separator)
                );

                if (label.matches(
                        "공연일시|공연일자|공연일정|공연기간|공연시간|일시"
                )) {

                    String value = line.substring(separator + 1).trim();

                    if (label.equals("공연시간")
                            && value.matches("^(약\\s*)?\\d+\\s*분.*")) {
                        collecting = false;
                        continue;
                    }

                    result.add(value);

                    collecting = true;
                    continue;
                }

                if (label.matches("[가-힣]+")) {
                    collecting = false;
                }
            }

            if (collecting && line.matches(
                    "^\\d{4}년.*|^\\d{4}\\..*"
            )) {
                result.add(line);
            }
        }

        return String.join(" / ", result);
    }

    public String extractPriceInfo(String html) {

        for (String line : extractLines(html)) {

            int separator = line.indexOf(':');

            if (separator < 0) {
                continue;
            }

            String label = normalizeLabel(
                    line.substring(0, separator)
            );

            if (label.matches(
                    "티켓가격|티켓가|등급및가격|가격"
            )) {

                return line.substring(separator + 1).trim();
            }
        }

        return "";
    }

    private String normalizeLabel(String label) {

        return label
                .replaceAll("\\([^)]*\\)", "")
                .replaceAll("[^가-힣]", "");
    }
}