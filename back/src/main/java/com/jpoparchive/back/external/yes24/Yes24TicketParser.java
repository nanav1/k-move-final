package com.jpoparchive.back.external.yes24;

import com.jpoparchive.back.external.yes24.dto.Yes24NoticeDto;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@Component
public class Yes24TicketParser {

    private static final String NOTICE_URL = "https://ticket.yes24.com/Notice";
    private static final Pattern NOTICE_ID = Pattern.compile("[#&?]id=(\\d+)");
    private static final Pattern PRODUCT_ID =
            Pattern.compile("jsf_base_GetSiteDetailURL\\(\\s*(\\d+)\\s*\\)");
    private static final Pattern NOTICE_DATE_LINE =
            Pattern.compile("^\\s*\\d{4}\\s*[년.\\-/]");
    private static final DateTimeFormatter OPEN_DATE =
            DateTimeFormatter.ofPattern("uuuu.MM.dd HH:mm");

    public List<Yes24NoticeDto> parseNoticeList(String html) {
        var document = Jsoup.parse(html, NOTICE_URL);
        Map<String, Yes24NoticeDto> notices = new LinkedHashMap<>();

        for (Element row : document.select(".noti-tbl tbody tr")) {
            var cells = row.select("td");
            if (cells.size() < 3 || !cells.get(0).text().equals("티켓오픈")) {
                continue;
            }

            Element link = cells.get(1).selectFirst("a[href]");
            Element title = link == null ? null : link.selectFirst("em:last-child");
            addNotice(notices, link, title, cells.get(2), null);
        }

        for (Element card : document.select(".notice-slide .swiper-slide, .ticketo .swiper-slide")) {
            addNotice(
                    notices,
                    card.selectFirst("a[href]"),
                    card.selectFirst(".ticket-tit"),
                    card.selectFirst(".ticket-date"),
                    card.selectFirst("img[src]")
            );
        }

        return List.copyOf(notices.values());
    }

    public NoticeDetail parseNoticeDetail(String html) {
        var document = Jsoup.parse(html, NOTICE_URL);
        Element notice = document.selectFirst("input#hdNotiID");
        if (notice == null || notice.val().isBlank()) {
            throw new IllegalArgumentException("YES24 공지 상세에서 공지 번호를 찾을 수 없습니다.");
        }

        Element product = document.selectFirst(
                ".noti-vt-btns a[href*=jsf_base_GetSiteDetailURL]"
        );
        Element poster = document.selectFirst(".noti-vt-left img[src]");
        Element overview = document.selectFirst(
                ".noti-view-coment:has(.noti-view-comen-tit:contains(공연 개요))"
                        + " .noti-view-comen-txt"
        );
        Map<String, String> fields = new LinkedHashMap<>();

        if (overview != null) {
            String previousLabel = "";
            for (String line : overview.wholeText().split("\\R")) {
                if (line.isBlank()) {
                    continue;
                }
                if (("공연일시".equals(previousLabel) || "공연기간".equals(previousLabel))
                        && NOTICE_DATE_LINE.matcher(line).find()) {
                    fields.merge(previousLabel, line.strip(), (first, next) -> first + " " + next);
                    continue;
                }

                String[] pair = line.replace('：', ':').split(":", 2);
                previousLabel = "";
                if (pair.length == 2) {
                    String label = pair[0].strip().replaceFirst("^[-–·*•]+", "")
                            .replaceAll("\\s+", "");
                    fields.putIfAbsent(label, pair[1].strip());
                    previousLabel = label;
                }
            }
        }

        Element heading = document.selectFirst(".noti-vt-tit");
        String fallbackTitle = heading == null ? null : heading.ownText();
        String title = fields.getOrDefault("공연제목", fields.getOrDefault("공연명", fallbackTitle));

        return new NoticeDetail(
                notice.val(),
                product == null ? null : extractId(PRODUCT_ID, product.attr("href")),
                poster == null ? null : poster.absUrl("src"),
                fields.get("공연장소"),
                fields.getOrDefault("공연일시", fields.get("공연기간")),
                fields.get("공연시간"),
                fields.get("티켓가격"),
                title
        );
    }

    private void addNotice(
            Map<String, Yes24NoticeDto> notices,
            Element link,
            Element title,
            Element date,
            Element image
    ) {
        if (link == null || date == null) {
            return;
        }

        String url = link.absUrl("href");
        String id = extractId(NOTICE_ID, url);
        String titleText = title == null ? link.text() : title.text();
        LocalDateTime openDate = parseOpenDate(date.text());

        if (id != null && !titleText.isBlank() && openDate != null) {
            notices.putIfAbsent(id, new Yes24NoticeDto(
                    id,
                    titleText,
                    openDate,
                    url,
                    image == null ? null : image.absUrl("src")
            ));
        }
    }

    private String extractId(Pattern pattern, String value) {
        var matcher = pattern.matcher(value);
        return matcher.find() ? matcher.group(1) : null;
    }

    private LocalDateTime parseOpenDate(String value) {
        String normalized = value.replaceAll("\\([^)]*\\)", "")
                .replaceAll("\\s+", " ")
                .strip();

        try {
            return LocalDateTime.parse(normalized, OPEN_DATE);
        } catch (DateTimeParseException ignored) {
            return null;
        }
    }

    public record NoticeDetail(
            String noticeId,
            String productId,
            String imageUrl,
            String venueName,
            String dateText,
            String timeText,
            String priceText,
            String title
    ) {
    }
}