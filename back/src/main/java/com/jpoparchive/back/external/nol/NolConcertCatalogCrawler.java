package com.jpoparchive.back.external.nol;

import com.jpoparchive.back.concert.dto.collection.ConcertCollectionDto;
import com.jpoparchive.back.concert.dto.collection.ConcertSessionDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class NolConcertCatalogCrawler {

    private static final String CATALOG_URL = "https://nol.yanolja.com/ticket/genre/concert";
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("uu.MM.dd").withResolverStyle(ResolverStyle.STRICT);

    private final NolRscParser rscParser;
    private final ObjectMapper objectMapper;
    private final String catalogFile;
    private final RestClient client;

    public NolConcertCatalogCrawler(
            NolRscParser rscParser,
            ObjectMapper objectMapper,
            @Value("${crawler.nol.catalog-file:}") String catalogFile
    ) {
        this.rscParser = rscParser;
        this.objectMapper = objectMapper;
        this.catalogFile = catalogFile;

        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5_000);
        factory.setReadTimeout(15_000);
        this.client = RestClient.builder().requestFactory(factory).build();
    }

    public List<ConcertCollectionDto> fetchUpcomingProducts(LocalDate today) {
        String html;
        if (catalogFile.isBlank()) {
            html = client.get().uri(CATALOG_URL).retrieve().body(String.class);
        } else {
            try {
                html = Files.readString(Path.of(catalogFile));
            } catch (IOException e) {
                throw new IllegalStateException("NOL 콘서트 목록 파일을 읽을 수 없습니다.", e);
            }
        }
        return parseUpcomingProducts(html, today);
    }

    List<ConcertCollectionDto> parseUpcomingProducts(String html, LocalDate today) {
        if (html == null || html.isBlank()) {
            throw new IllegalStateException("NOL 콘서트 목록 응답이 비어 있습니다.");
        }

        for (String row : rscParser.extractRscData(html).split("\\R")) {
            if (!row.contains("\"queryKey\":[\"plp\",\"items\"")
                    || !row.contains("\"ENTERTAINMENT:CONCERT\"")) {
                continue;
            }

            JsonNode record = objectMapper.readTree(row.substring(row.indexOf(':') + 1));
            for (JsonNode queries : record.findValues("queries")) {
                for (JsonNode query : queries) {
                    if (isConcertCatalog(query.path("queryKey"))) {
                        return readCompletePages(query.path("state").path("data").path("pages"), today);
                    }
                }
            }
        }

        throw new IllegalStateException("NOL 콘서트 상품 목록 데이터를 찾을 수 없습니다.");
    }

    private boolean isConcertCatalog(JsonNode key) {
        if (!"plp".equals(key.path(0).asString("")) || !"items".equals(key.path(1).asString(""))
                || !"ENTERTAINMENT:CONCERT".equals(key.path(2).path("target").asString(""))) {
            return false;
        }
        for (JsonNode filter : key.path(2).path("filters")) {
            if ("REGION_FILTER".equals(filter.path("key").asString(""))
                    && "ALL".equals(filter.path("code").asString(""))) {
                return true;
            }
        }
        return false;
    }

    private List<ConcertCollectionDto> readCompletePages(JsonNode pages, LocalDate today) {
        if (!pages.isArray() || pages.isEmpty()) {
            throw new IllegalStateException("NOL 콘서트 목록에 페이지 정보가 없습니다.");
        }

        Map<String, ConcertCollectionDto> products = new LinkedHashMap<>();
        for (int index = 0; index < pages.size(); index++) {
            JsonNode page = pages.path(index);
            JsonNode paging = page.path("paging");
            if (paging.path("current").asInt() != index + 1 || !page.path("items").isArray()) {
                throw new IllegalStateException("NOL 콘서트 목록 페이지 순서를 확인할 수 없습니다.");
            }

            for (JsonNode item : page.path("items")) {
                if (!"PRODUCT_ITEM".equals(item.path("type").asString(""))) {
                    continue;
                }
                ConcertCollectionDto product = readProduct(item.path("data"), today);
                if (product != null) {
                    products.putIfAbsent(product.externalProductId(), product);
                }
            }
        }

        if (!pages.path(pages.size() - 1).path("paging").path("isLast").asBoolean(false)) {
            throw new IllegalStateException("NOL 콘서트 목록에 마지막 페이지가 포함되어 있지 않습니다.");
        }
        return List.copyOf(products.values());
    }

    private ConcertCollectionDto readProduct(JsonNode data, LocalDate today) {
        String title = data.path("title").asString("").strip();
        String id = data.path("id").asString("").split(":", 2)[0];
        String url = data.path("action").path("web").asString("");
        if (!id.matches("[A-Za-z0-9]+") || title.isBlank()) {
            throw new IllegalStateException("NOL 콘서트 상품 식별자를 확인할 수 없습니다. productId=" + id);
        }
        if (!isMatchingProductUrl(url, id)) {
            url = "https://nol.yanolja.com/ticket/products/" + id;
        }

        String[] dates = data.path("dateInfo").asString("").strip().split("\\s*[~-]\\s*", 2);
        LocalDate start = LocalDate.parse(dates[0], DATE_FORMAT);
        LocalDate end = dates.length == 1 ? start : LocalDate.parse(dates[1], DATE_FORMAT);
        if (end.isBefore(start)) {
            throw new IllegalStateException("NOL 콘서트의 공연 기간이 올바르지 않습니다. productId=" + id);
        }
        if (end.isBefore(today)) {
            return null;
        }

        List<ConcertSessionDto> sessions = start.equals(end)
                ? List.of(new ConcertSessionDto(start, null)) : List.of();
        return new ConcertCollectionDto(
                "NOL", null, id, url, title, data.path("locationDetails").path(0).asString(null),
                data.path("thumbnail").asString(null), List.of(), sessions, List.of(), List.of(), start, end
        );
    }

    private boolean isMatchingProductUrl(String value, String productId) {
        URI url = URI.create(value);
        return "https".equals(url.getScheme()) && "nol.yanolja.com".equals(url.getHost())
                && url.getPath().startsWith("/ticket/") && url.getPath().endsWith("/products/" + productId);
    }
}
