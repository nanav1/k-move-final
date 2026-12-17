package com.jpoparchive.back.external.nol;

import com.jpoparchive.back.external.nol.dto.NolNoticeDto;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.nio.charset.StandardCharsets;
import tools.jackson.databind.node.ObjectNode;
@Component
public class NolRscParser {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public List<NolNoticeDto> parseNoticeList(String html) {

        String rscData = extractRscData(html);

        Map<String, String> references =
                extractTextReferences(rscData);

        System.out.println("문자열 참조값: " + references.size());

        Map<Integer, NolNoticeDto> notices = new LinkedHashMap<>();

        Pattern pattern = Pattern.compile(
                "\\{\\s*\"ticket_dates\"\\s*:"
        );

        Matcher matcher = pattern.matcher(rscData);

        int candidateCount = 0;

        while (matcher.find()) {

            candidateCount++;

            int start = matcher.start();

            try {
                String json = extractJsonObject(rscData, start);

                JsonNode node = objectMapper.readTree(json);

                if (node instanceof ObjectNode objectNode) {

                    resolveTextReference(
                            objectNode, "goods_info", references
                    );

                    resolveTextReference(
                            objectNode, "casting_info", references
                    );
                }

                collectNotices(node, notices);

            } catch (Exception e) {
                System.out.println(
                        "공연 객체 파싱 실패: " + candidateCount
                                + " / " + e.getClass().getSimpleName()
                );
            }
        }

        System.out.println("공연 객체 발견: " + candidateCount);
        System.out.println("공연 객체 추출: " + notices.size());

        return new ArrayList<>(notices.values());
    }

    private String extractRscData(String html) {

        StringBuilder result = new StringBuilder();

        for (Element script : Jsoup.parse(html).select("script")) {

            String data = script.data().trim();

            String prefix = "self.__next_f.push(";

            if (!data.startsWith(prefix)) {
                continue;
            }

            int end = data.lastIndexOf(')');

            if (end < prefix.length()) {
                continue;
            }

            String json = data.substring(prefix.length(), end);

            JsonNode node = objectMapper.readTree(json);

            if (node.isArray()
                    && node.size() >= 2
                    && node.get(0).asInt() == 1
                    && node.get(1).isTextual()) {

                result.append(node.get(1).asText());
            }
        }

        return result.toString();
    }

    private void collectNotices(
            JsonNode node,
            Map<Integer, NolNoticeDto> notices
    ) {

        if (node.isObject()
                && node.hasNonNull("id")
                && node.hasNonNull("title")
                && node.has("goods_code")
                && node.has("ticket_dates")) {

            NolNoticeDto notice =
                    objectMapper.treeToValue(node, NolNoticeDto.class);

            if (notices.containsKey(notice.id())) {
                System.out.println(
                        "중복 공지 ID: " + notice.id()
                                + " / " + notice.title()
                );
            }

            notices.putIfAbsent(notice.id(), notice);

            return;
        }

        if (node.isObject() || node.isArray()) {

            for (JsonNode child : node) {
                collectNotices(child, notices);
            }
        }
    }

    private String extractJsonObject(String data, int start) {

        int depth = 0;

        boolean inString = false;
        boolean escaped = false;

        for (int i = start; i < data.length(); i++) {

            char ch = data.charAt(i);

            if (inString) {

                if (escaped) {
                    escaped = false;
                } else if (ch == '\\') {
                    escaped = true;
                } else if (ch == '"') {
                    inString = false;
                }

                continue;
            }

            if (ch == '"') {
                inString = true;
            } else if (ch == '{') {
                depth++;
            } else if (ch == '}') {
                depth--;

                if (depth == 0) {
                    return data.substring(start, i + 1);
                }
            }
        }

        throw new IllegalArgumentException(
                "JSON 객체의 끝을 찾을 수 없습니다."
        );
    }

    private Map<String, String> extractTextReferences(String rscData) {

        Map<String, String> references = new LinkedHashMap<>();

        byte[] bytes = rscData.getBytes(StandardCharsets.UTF_8);

        Pattern pattern = Pattern.compile(
                "([0-9a-f]+):T([0-9a-f]+),"
        );

        String byteText = new String(
                bytes, StandardCharsets.ISO_8859_1
        );

        Matcher matcher = pattern.matcher(byteText);

        int position = 0;

        while (matcher.find(position)) {

            String id = matcher.group(1);
            int length = Integer.parseInt(matcher.group(2), 16);

            int start = matcher.end();

            if (length > bytes.length - start) {
                break;
            }

            String value = new String(
                    bytes,
                    start,
                    length,
                    StandardCharsets.UTF_8
            );

            references.put("$" + id, value);

            position = start + length;
        }

        return references;
    }

    private void resolveTextReference(
            ObjectNode node,
            String fieldName,
            Map<String, String> references
    ) {

        JsonNode field = node.get(fieldName);

        if (field == null || !field.isTextual()) {
            return;
        }

        String value = field.asText();

        if (value.matches("\\$[0-9a-f]+")) {

            node.put(fieldName, references.get(value));
        }
    }
}