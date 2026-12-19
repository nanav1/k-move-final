package com.jpoparchive.back.external.melon;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class MelonConcertCatalogCrawler {

    private static final Logger log = LoggerFactory.getLogger(MelonConcertCatalogCrawler.class);
    private static final String BASE_URL = "https://ticket.melon.com";
    private static final String IMAGE_BASE_URL = "https://cdnticket.melon.co.kr";
    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter
            .ofPattern("uuuu.MM.dd")
            .withResolverStyle(ResolverStyle.STRICT);

    private final RestClient restClient;

    public MelonConcertCatalogCrawler() {
        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(5_000);
        requestFactory.setReadTimeout(15_000);

        restClient = RestClient.builder()
                .baseUrl(BASE_URL)
                .requestFactory(requestFactory)
                .build();
    }

    public List<Product> fetchUpcomingProducts() {
        JsonNode response = restClient.get()
                .uri("/performance/ajax/prodList.json"
                        + "?commCode=&sortType=HIT&perfGenreCode=GENRE_CON_ALL"
                        + "&perfThemeCode=&filterCode=FILTER_ALL&v=1")
                .retrieve()
                .body(JsonNode.class);

        return parseUpcomingProducts(response, LocalDate.now(KST));
    }

    List<Product> parseUpcomingProducts(JsonNode response, LocalDate today) {
        if (response == null
                || !"0".equals(response.path("result").asString(""))
                || !response.path("data").isArray()) {
            throw new IllegalStateException("멜론 콘서트 상품 목록 응답을 읽을 수 없습니다.");
        }

        Map<String, Product> products = new LinkedHashMap<>();

        for (JsonNode row : response.path("data")) {
            String id = row.path("prodId").asString("");
            String title = row.path("title").asString("").strip();
            if (!id.matches("[0-9]+") || title.isEmpty()) {
                continue;
            }

            String[] period = row.path("periodInfo").asString("").strip()
                    .split("\\s+-\\s+", 2);
            if (period.length != 2) {
                log.warn("멜론 상품의 공연 기간을 읽을 수 없습니다. prodId={}", id);
                continue;
            }

            LocalDate startDate;
            LocalDate endDate;

            try {
                startDate = LocalDate.parse(period[0], DATE_FORMAT);
                endDate = LocalDate.parse(period[1], DATE_FORMAT);
            } catch (DateTimeParseException e) {
                log.warn("멜론 상품의 공연 날짜를 읽을 수 없습니다. prodId={}", id);
                continue;
            }

            if (endDate.isBefore(startDate) || endDate.isBefore(today)) {
                continue;
            }

            String posterPath = row.path("posterImg").asString("");
            products.putIfAbsent(id, new Product(
                    id,
                    title,
                    row.path("placeName").asString(null),
                    startDate,
                    endDate,
                    row.path("perfTimeInfo").asString(""),
                    BASE_URL + "/performance/index.htm?prodId=" + id,
                    posterPath.startsWith("/") ? IMAGE_BASE_URL + posterPath : null
            ));
        }

        return List.copyOf(products.values());
    }

    public record Product(
            String productId,
            String title,
            String venueName,
            LocalDate startDate,
            LocalDate endDate,
            String performanceTimeHtml,
            String productUrl,
            String imageUrl
    ) {
    }
}