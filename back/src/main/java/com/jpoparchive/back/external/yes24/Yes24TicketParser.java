package com.jpoparchive.back.external.yes24;

import com.jpoparchive.back.external.yes24.dto.Yes24NoticeDto;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class Yes24TicketParser {

    private static final String BASE_URL =
            "https://ticket.yes24.com";

    private static final Pattern NOTICE_ID_PATTERN =
            Pattern.compile("[#&?]id=(\\d+)");

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("uuuu.MM.dd HH:mm");

    public List<Yes24NoticeDto> parseNoticeList(String html) {

        Document document = Jsoup.parse(html, BASE_URL);

        List<Yes24NoticeDto> notices = new ArrayList<>();

        for (Element item : document.select(
                ".notice-slide .swiper-slide")) {

            Element link = item.selectFirst("a[href]");
            Element title = item.selectFirst(".ticket-tit");
            Element date = item.selectFirst(".ticket-date");
            Element image = item.selectFirst("img[src]");

            if (link == null || title == null || date == null) {
                continue;
            }

            String originalUrl = link.absUrl("href");

            String noticeId = extractNoticeId(originalUrl);

            LocalDateTime ticketOpenDate =
                    parseTicketOpenDate(date.text());

            if (noticeId == null || ticketOpenDate == null
                    || title.text().isBlank()) {
                continue;
            }

            String imageUrl = image == null
                    ? null : image.absUrl("src");

            notices.add(new Yes24NoticeDto(
                    noticeId,
                    title.text(),
                    ticketOpenDate,
                    originalUrl,
                    imageUrl
            ));
        }

        return notices.stream().distinct().toList();
    }

    private String extractNoticeId(String url) {

        Matcher matcher = NOTICE_ID_PATTERN.matcher(url);

        return matcher.find() ? matcher.group(1) : null;
    }

    private LocalDateTime parseTicketOpenDate(String text) {

        String normalized = text
                .replaceAll("\\([^)]*\\)", "")
                .replaceAll("\\s+", " ")
                .trim();

        try {
            return LocalDateTime.parse(
                    normalized, DATE_FORMATTER
            );
        } catch (java.time.format.DateTimeParseException e) {
            return null;
        }
    }
}