package com.jpoparchive.back.external.yes24;

import org.jsoup.Jsoup;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

@Component
public class Yes24TicketCrawler {

    private static final String BASE_URL = "https://ticket.yes24.com";
    private static final int PAGE_SIZE = 10;
    private static final String CONCERT_GENRE = "15456";

    private static final int CATALOG_PAGE_SIZE = 20;
    private static final Pattern CATALOG_PRODUCT = Pattern.compile("jsf_base_GoToPerfDetail\\((\\d+)\\)");

    private final RestClient restClient;

    public Yes24TicketCrawler() {
        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(5_000);
        requestFactory.setReadTimeout(10_000);

        restClient = RestClient.builder()
                .baseUrl(BASE_URL)
                .requestFactory(requestFactory)
                .build();
    }

    public String fetchNoticeList(int page) {
        if (page < 1) {
            throw new IllegalArgumentException("페이지 번호는 1 이상이어야 합니다.");
        }

        var form = new LinkedMultiValueMap<String, String>();
        form.add("page", String.valueOf(page));
        form.add("size", String.valueOf(PAGE_SIZE));
        form.add("genre", CONCERT_GENRE);
        form.add("province", "");
        form.add("order", "1");
        form.add("searchType", "All");
        form.add("searchText", "");

        return postNotice("/New/Notice/Ajax/axList.aspx", form);
    }

    public String fetchNoticeDetail(String noticeId) {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("bId", noticeId);
        form.add("genre", CONCERT_GENRE);
        form.add("province", "");
        form.add("order", "1");

        return postNotice("/New/Notice/Ajax/axRead.aspx", form);
    }

    public List<String> fetchCatalogProductIds() {
        Set<String> ids = new LinkedHashSet<>();
        int totalPages = 1;

        for (int page = 1; page <= totalPages; page++) {
            String html = requireHtml(restClient.get()
                    .uri("/New/Genre/Ajax/GenreList_Data.aspx"
                                    + "?genre={genre}&sort=3&area=&genretype=1&pCurPage={page}&pPageSize={size}",
                            CONCERT_GENRE, page, CATALOG_PAGE_SIZE)
                    .retrieve().body(String.class));

            var document = Jsoup.parse(html);
            var totalField = document.selectFirst("#ListTotalCnt");
            if (totalField == null) {
                throw new IllegalStateException("YES24 상품 목록 건수를 찾을 수 없습니다.");
            }
            int total = Integer.parseInt(totalField.val());
            if (page == 1) {
                totalPages = (int) ((total + (long) CATALOG_PAGE_SIZE - 1) / CATALOG_PAGE_SIZE);
            }

            int previousSize = ids.size();
            for (var link : document.select(".ms-list-imgs a[onclick]")) {
                var matcher = CATALOG_PRODUCT.matcher(link.attr("onclick"));
                if (matcher.find()) {
                    ids.add(matcher.group(1));
                }
            }
            if (total > (page - 1) * (long) CATALOG_PAGE_SIZE && ids.size() == previousSize) {
                throw new IllegalStateException("YES24 상품 목록 페이지를 읽지 못했습니다. page=" + page);
            }
        }

        return List.copyOf(ids);
    }

    public String fetchProductDetail(String productId) {
        return requireHtml(restClient.get()
                .uri("/Perf/{productId}", productId)
                .retrieve()
                .body(String.class));
    }

    private String postNotice(String path, MultiValueMap<String, String> form) {
        return requireHtml(restClient.post()
                .uri(path)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(String.class));
    }

    private String requireHtml(String html) {
        if (html == null || html.isBlank()) {
            throw new IllegalStateException("YES24에서 빈 응답을 받았습니다.");
        }
        return html;
    }
}