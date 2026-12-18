package com.jpoparchive.back.external.ticketlink;

import com.jpoparchive.back.external.ticketlink.dto.TicketlinkNoticeDto;
import com.jpoparchive.back.external.ticketlink.dto.TicketlinkNoticeDetailDto;
import com.jpoparchive.back.concert.dto.collection.TicketScheduleDto;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class TicketlinkTicketParser {

    private final TicketlinkDateParser dateParser;
    private final TicketlinkPriceParser priceParser;

    private static final String BASE_URL =
            "https://www.ticketlink.co.kr";

    public TicketlinkNoticeDetailDto parseNoticeDetail(
            TicketlinkNoticeDto notice) {

        Document document = Jsoup.parse(
                notice.content() == null ? "" : notice.content());

        String title = parseTitle(notice, document);

        String venue = notice.placeName();

        if (venue == null || venue.isBlank()) {
            venue = extractField(document, "공연 장소");
        }

        String period = extractField(document, "공연 기간");
        String time = extractField(document, "공연 시간");
        String price = extractField(document, "티켓 가격");

        return new TicketlinkNoticeDetailDto(
                String.valueOf(notice.noticeId()),
                notice.productId() == null
                        ? null : notice.productId().toString(),
                title,
                BASE_URL + "/help/notice/" + notice.noticeId(),
                notice.imagePath(),
                venue,
                extractField(document, "관람 등급"),
                extractField(document, "관람 시간"),
                List.of(),
                dateParser.parseSessions(period, time),
                parseTicketSchedules(notice),
                priceParser.parseSeatPrices(price)
        );
    }

    private String parseTitle(
            TicketlinkNoticeDto notice, Document document) {

        for (Element paragraph : document.select("p, div")) {

            if (paragraph.text().contains("티켓오픈 안내")) {

                Element bold = paragraph.selectFirst("b");

                if (bold != null && !bold.text().isBlank()) {
                    return bold.text();
                }
            }
        }

        if (notice.title() == null) {
            return null;
        }

        return notice.title()
                .replaceAll("(?i)</?b>", "")
                .replaceFirst("\\s*티켓\\s*오픈\\s*안내.*$", "")
                .trim();
    }

    private String extractField(
            Document document, String label) {

        for (Element paragraph : document.select("p, div")) {

            String text = paragraph.text()
                    .replace('\u00a0', ' ')
                    .trim();

            int colon = text.indexOf(':');

            if (colon < 0) {
                continue;
            }

            String fieldName = text.substring(0, colon)
                    .replaceAll("\\s+", "");

            if (fieldName.equals(label.replaceAll("\\s+", ""))) {
                return text.substring(colon + 1).trim();
            }
        }

        return null;
    }

    private List<TicketScheduleDto> parseTicketSchedules(
            TicketlinkNoticeDto notice) {

        if (notice.ticketOpenDatetime() == null
                || notice.ticketOpenDatetime().isBlank()) {
            return List.of();
        }

        LocalDateTime startAt;

        try {
            startAt = LocalDateTime.parse(
                    notice.ticketOpenDatetime());
        } catch (DateTimeParseException e) {
            return List.of();
        }

        String saleUrl = notice.reserveWebUrl();

        if (saleUrl != null && saleUrl.startsWith("/")) {
            saleUrl = BASE_URL + saleUrl;
        }

        if (saleUrl != null && saleUrl.isBlank()) {
            saleUrl = null;
        }

        return List.of(new TicketScheduleDto(
                "티켓오픈",
                startAt,
                null,
                saleUrl,
                null,
                notice.noticeId() == null ? null : "notice:" + notice.noticeId()
        ));
    }
}