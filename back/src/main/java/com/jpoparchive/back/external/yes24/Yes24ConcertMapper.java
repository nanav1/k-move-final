package com.jpoparchive.back.external.yes24;

import com.jpoparchive.back.concert.dto.collection.ConcertCollectionDto;
import com.jpoparchive.back.concert.dto.collection.ConcertSessionDto;
import com.jpoparchive.back.concert.dto.collection.SeatPriceDto;
import com.jpoparchive.back.concert.dto.collection.TicketScheduleDto;
import com.jpoparchive.back.external.melon.parser.MelonDateParser;
import com.jpoparchive.back.external.yes24.dto.Yes24NoticeDto;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Component
public class Yes24ConcertMapper {

    private static final String PRODUCT_URL = "https://ticket.yes24.com/Perf/";
    private static final Pattern TIME = Pattern.compile("([01]?\\d|2[0-3]):([0-5]\\d)");
    private static final Pattern SEAT_PRICE =
            Pattern.compile("([^,，/\\n]+?)\\s+([0-9]+(?:,[0-9]{3})*)\\s*원");

    private final ObjectMapper objectMapper;

    private final MelonDateParser dateParser;

    public Yes24ConcertMapper(ObjectMapper objectMapper, MelonDateParser dateParser) {
        this.objectMapper = objectMapper;
        this.dateParser = dateParser;
    }

    public ConcertCollectionDto toCollectionDto(
            Yes24NoticeDto notice,
            Yes24TicketParser.NoticeDetail detail,
            String productHtml
    ) {
        if (!notice.externalNoticeId().equals(detail.noticeId()) || detail.productId() == null) {
            throw new IllegalArgumentException("YES24 공지와 상품 번호를 확인할 수 없습니다.");
        }

        String productUrl = PRODUCT_URL + detail.productId();
        Document document = Jsoup.parse(productHtml, productUrl);
        JsonNode event = readEvent(document);
        String title = event.path("name").asString(notice.noticeTitle());
        String venue = event.path("location").path("name").asString(detail.venueName());
        String image = detail.imageUrl() == null ? notice.imageUrl() : detail.imageUrl();

        return new ConcertCollectionDto(
                "YES24",
                notice.externalNoticeId(),
                detail.productId(),
                productUrl,
                title,
                venue,
                image,
                readArtists(event.path("performer")),
                readSessions(document, event, detail),
                List.of(new TicketScheduleDto(
                        "GENERAL", notice.ticketOpenDate(), null, productUrl, null
                )),
                readPrices(detail.priceText())
        );
    }

    public ConcertCollectionDto toCatalogDto(String productId, String html, LocalDate today) {
        String url = PRODUCT_URL + productId;
        Document document = Jsoup.parse(html, url);
        JsonNode event = readEvent(document);
        if (readEndDate(event).isBefore(today)) {
            return null;
        }

        var poster = document.selectFirst("meta[property=og:image]");
        String image = poster == null ? null : poster.absUrl("content");
        List<ConcertSessionDto> sessions = readSessions(document, event, null).stream()
                .filter(session -> !session.concertDate().isBefore(today))
                .toList();
        if (sessions.isEmpty()) {
            return null;
        }

        String ticketOpen = event.path("offers").path("validFrom").asString("");
        return new ConcertCollectionDto(
                "YES24", null, productId, url, event.path("name").asString(""),
                event.path("location").path("name").asString(null), image,
                readArtists(event.path("performer")), sessions,
                readCatalogTicketSchedule(ticketOpen, url), List.of()
        );
    }

    private List<TicketScheduleDto> readCatalogTicketSchedule(String ticketOpen, String url) {
        if (ticketOpen.isBlank()) {
            return List.of();
        }
        try {
            return List.of(new TicketScheduleDto(
                    "GENERAL", LocalDateTime.parse(ticketOpen), null, url, null
            ));
        } catch (DateTimeParseException e) {
            return List.of();
        }
    }

    private JsonNode readEvent(Document document) {
        for (var script : document.select("script[type=application/ld+json]")) {
            JsonNode node = objectMapper.readTree(script.data());
            if ("Event".equals(node.path("@type").asString())) {
                return node;
            }
        }

        throw new IllegalArgumentException("YES24 상품 페이지에서 공연 정보를 찾을 수 없습니다.");
    }

    private List<String> readArtists(JsonNode performer) {
        List<String> artists = new ArrayList<>();

        for (JsonNode artist : performer.isArray() ? performer : List.of(performer)) {
            String name = artist.path("name").asString("").strip();
            if (!name.isEmpty() && !artists.contains(name)) {
                artists.add(name);
            }
        }

        return artists;
    }

    private List<ConcertSessionDto> readSessions(
            Document document,
            JsonNode event,
            Yes24TicketParser.NoticeDetail detail
    ) {
        LocalDate start = LocalDate.parse(event.path("startDate").asString());
        LocalDate end = readEndDate(event);
        var schedule = document.selectFirst(".rn-product-area3 dt:containsOwn(공연시간 안내) + dd");
        String text = schedule == null ? "" : schedule.wholeText();
        List<ConcertSessionDto> sessions = parseExplicitSessions(text, start, end);
        if (!sessions.isEmpty()) {
            return sessions;
        }

        if (detail != null && detail.dateText() != null) {
            sessions = parseExplicitSessions(detail.dateText(), start, end);
            if (!sessions.isEmpty()) {
                return sessions;
            }
        }

        if (!start.equals(end)) {
            throw new IllegalArgumentException("YES24 공연의 개별 회차를 확인할 수 없습니다.");
        }

        String timeText = detail == null ? "" : detail.timeText();
        var matcher = TIME.matcher(timeText == null ? "" : timeText.strip());
        LocalTime time = matcher.matches()
                ? LocalTime.of(Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2)))
                : null;
        return List.of(new ConcertSessionDto(start, time));
    }

    private List<ConcertSessionDto> parseExplicitSessions(String text, LocalDate start, LocalDate end) {
        return dateParser.parseSessions(text).stream()
                .filter(session -> !session.concertDate().isBefore(start))
                .filter(session -> !session.concertDate().isAfter(end))
                .map(session -> new ConcertSessionDto(session.concertDate(), session.startTime()))
                .distinct()
                .toList();
    }

    private LocalDate readEndDate(JsonNode event) {
        return LocalDate.parse(event.path("endDate").asString(event.path("startDate").asString()));
    }

    private List<SeatPriceDto> readPrices(String text) {
        if (text == null) {
            return List.of();
        }

        List<SeatPriceDto> prices = new ArrayList<>();
        var matcher = SEAT_PRICE.matcher(text);

        while (matcher.find()) {
            String seat = matcher.group(1).strip();
            int price = Integer.parseInt(matcher.group(2).replace(",", ""));
            prices.add(new SeatPriceDto(seat, price));
        }

        return prices;
    }
}