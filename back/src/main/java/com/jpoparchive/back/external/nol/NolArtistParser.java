package com.jpoparchive.back.external.nol;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class NolArtistParser {

    private final NolDetailParser detailParser;

    public List<String> parseArtists(String castingInfo) {

        List<String> lines =
                detailParser.extractLines(castingInfo);

        List<String> artists = new ArrayList<>();

        for (String line : lines) {

            String text = line
                    .replaceFirst("^[-▶]\\s*", "")
                    .trim();

            if (text.matches(
                    "^(출연|출연진|출연배우|게스트)\\s*:.*"
            )) {

                addArtists(
                        artists,
                        text.substring(text.indexOf(':') + 1)
                );

            } else if (lines.size() == 1
                    && !text.contains(":")
                    && !text.contains("ㅣ")
                    && !text.contains("[")
                    && !text.contains("_")
                    && !text.contains("役")) {

                addArtists(artists, text);
            }
        }

        return artists.stream()
                .distinct()
                .toList();
    }

    private void addArtists(
            List<String> artists,
            String text
    ) {

        for (String name : text.split(",")) {

            String value = name.trim();

            if (!value.isBlank()) {
                artists.add(value);
            }
        }
    }
}