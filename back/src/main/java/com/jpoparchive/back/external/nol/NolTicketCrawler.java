package com.jpoparchive.back.external.nol;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class NolTicketCrawler {

    private static final String NOTICE_URL =
            "https://nol.yanolja.com/ticket/display/upcoming";

    private final RestClient restClient = RestClient.create();

    @Value("${crawler.nol.enabled:false}")
    private boolean enabled;

    public String fetchNoticeHtml() {

        if (!enabled) {
            throw new IllegalStateException(
                    "NOL 외부 수집이 비활성화되어 있습니다."
            );
        }

        String html = restClient.get()
                .uri(NOTICE_URL)
                .retrieve()
                .body(String.class);

        if (html == null || html.isBlank()) {
            throw new IllegalStateException(
                    "NOL 응답 데이터가 없습니다."
            );
        }

        return html;
    }
}