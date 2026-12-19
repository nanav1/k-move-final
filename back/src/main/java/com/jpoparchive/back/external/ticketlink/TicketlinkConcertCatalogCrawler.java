package com.jpoparchive.back.external.ticketlink;

import com.jpoparchive.back.concert.dto.collection.ConcertCollectionDto;
import com.jpoparchive.back.concert.dto.collection.ConcertSessionDto;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class TicketlinkConcertCatalogCrawler {

    private static final String PRODUCT_URL = "https://www.ticketlink.co.kr/product/";
    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private final RestClient restClient;

    public TicketlinkConcertCatalogCrawler() {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5_000);
        factory.setReadTimeout(10_000);
        restClient = RestClient.builder()
                .baseUrl("https://mapi.ticketlink.co.kr/mapi")
                .requestFactory(factory)
                .build();
    }

    public List<Product> fetchUpcomingProducts(LocalDate today) {
        Map<String, Product> products = new LinkedHashMap<>();
        int pages = 1;

        for (int page = 1; page <= pages; page++) {
            JsonNode data = readData("/productList/show"
                    + "?page={page}&categoryId=14&categoryLevel=2&orderByCategory=DEFAULT", page);
            if (!data.path("result").isArray() || !data.path("paging").path("pageCount").isIntegralNumber()) {
                throw new IllegalStateException("티켓링크 상품 목록의 페이지 정보를 읽지 못했습니다.");
            }
            if (page == 1) {
                pages = data.path("paging").path("pageCount").asInt();
            }

            for (JsonNode row : data.path("result")) {
                String id = row.path("productId").asString("");
                if (!id.matches("[0-9]+") || row.path("category2Id").asInt() != 14) {
                    continue;
                }
                LocalDate start = readEpochDate(row.path("startDate")).toLocalDate();
                LocalDate end = readEpochDate(row.path("endDate")).toLocalDate();
                if (!end.isBefore(today)) {
                    products.putIfAbsent(id, new Product(id, row.path("productName").asString(""),
                            row.path("hallName").asString(null), row.path("productImagePath").asString(null),
                            start, end));
                }
            }
        }

        return List.copyOf(products.values());
    }

    public ConcertCollectionDto toCatalogDto(Product product, LocalDate today) {
        JsonNode dates = readData("/product/{id}/datesByUtc", product.id());
        if (!dates.isArray()) {
            throw new IllegalStateException("티켓링크 공연일 응답을 읽을 수 없습니다.");
        }

        List<ConcertSessionDto> sessions = new ArrayList<>();
        for (JsonNode row : dates) {
            ZonedDateTime date = readShowDate(row);
            if (!date.toLocalDate().isBefore(today)
                    && !date.toLocalDate().isBefore(product.startDate())
                    && !date.toLocalDate().isAfter(product.endDate())) {
                sessions.add(new ConcertSessionDto(date.toLocalDate(), date.toLocalTime()));
            }
        }
        if (sessions.isEmpty()) {
            if (product.startDate().equals(product.endDate())) {
                sessions.add(new ConcertSessionDto(product.startDate(), null));
            } else {
                throw new IllegalStateException("티켓링크 공연의 개별 회차를 확인할 수 없습니다.");
            }
        }

        String image = product.imageUrl();
        if (image != null && image.startsWith("//")) {
            image = "https:" + image;
        }
        return new ConcertCollectionDto(
                "TICKETLINK", null, product.id(), PRODUCT_URL + product.id(), product.title(),
                product.venue(), image, List.of(), sessions.stream().distinct().toList(), List.of(), List.of()
        );
    }

    private JsonNode readData(String path, Object value) {
        JsonNode response = restClient.get().uri(path, value).retrieve().body(JsonNode.class);
        if (response == null || !response.path("success").asBoolean(false) || !response.hasNonNull("data")) {
            throw new IllegalStateException("티켓링크 상품 정보를 읽을 수 없습니다.");
        }
        return response.path("data");
    }

    private ZonedDateTime readShowDate(JsonNode row) {
        JsonNode utc = row.path("productDateUTC");
        if (utc.isIntegralNumber()) {
            return readEpochDate(utc);
        }
        String date = utc.asString("");
        if (!date.isBlank()) {
            return OffsetDateTime.parse(date).atZoneSameInstant(KST);
        }
        return readEpochDate(row.path("productDate"));
    }

    private ZonedDateTime readEpochDate(JsonNode value) {
        if (!value.isIntegralNumber()) {
            throw new IllegalStateException("티켓링크 상품 날짜 값이 없습니다.");
        }
        return Instant.ofEpochMilli(value.asLong()).atZone(KST);
    }

    public record Product(
            String id, String title, String venue, String imageUrl, LocalDate startDate, LocalDate endDate
    ) {
    }
}
