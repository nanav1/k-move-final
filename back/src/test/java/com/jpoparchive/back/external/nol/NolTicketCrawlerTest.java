package com.jpoparchive.back.external.nol;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class NolTicketCrawlerTest {

    @Test
    @EnabledIfEnvironmentVariable(
            named = "NOL_COLLECTION_AUTHORIZED",
            matches = "true"
    )
    void fetchNoticeHtmlTest() {

        NolTicketCrawler crawler = new NolTicketCrawler();

        ReflectionTestUtils.setField(crawler, "enabled", true);

        String html = crawler.fetchNoticeHtml();

        assertNotNull(html);
        assertFalse(html.isBlank());

        NolRscParser parser = new NolRscParser();

        var notices = parser.parseNoticeList(html);

        System.out.println("HTML 길이: " + html.length());
        System.out.println("수집 건수: " + notices.size());

        assertFalse(notices.isEmpty());

        for (var notice : notices) {
            System.out.println(notice.title());
        }
    }
}