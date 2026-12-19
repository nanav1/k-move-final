package com.jpoparchive.back.external.yes24;

import com.jpoparchive.back.concert.dto.collection.ConcertCollectionDto;
import com.jpoparchive.back.concert.dto.collection.ConcertSessionDto;
import com.jpoparchive.back.concert.dto.collection.SeatPriceDto;
import com.jpoparchive.back.concert.dto.collection.TicketScheduleDto;
import com.jpoparchive.back.external.yes24.dto.Yes24NoticeDto;
import org.jsoup.Jsoup;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.time.LocalTime;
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

    public Yes24ConcertMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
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
        JsonNode event = readEvent(productHtml);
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
                readSessions(event, detail),
                List.of(new TicketScheduleDto(
                        "GENERAL", notice.ticketOpenDate(), null, productUrl, null
                )),
                readPrices(detail.priceText())
        );
    }

    private JsonNode readEvent(String html) {
        for (var script : Jsoup.parse(html).select("script[type=application/ld+json]")) {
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
            JsonNode event,
            Yes24TicketParser.NoticeDetail detail
    ) {
        LocalDate start = LocalDate.parse(event.path("startDate").asString());
        LocalDate end = LocalDate.parse(event.path("endDate").asString(start.toString()));
        String timeText = detail.timeText() == null ? detail.dateText() : detail.timeText();
        var matcher = TIME.matcher(timeText == null ? "" : timeText.strip());

        if (!start.equals(end) || !matcher.matches()) {
            throw new IllegalArgumentException("YES24 공지에서 단일 공연 회차를 확인할 수 없습니다.");
        }

        LocalTime time = LocalTime.of(
                Integer.parseInt(matcher.group(1)),
                Integer.parseInt(matcher.group(2))
        );
        return List.of(new ConcertSessionDto(start, time));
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