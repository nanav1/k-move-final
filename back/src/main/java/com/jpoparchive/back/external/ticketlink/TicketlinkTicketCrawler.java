package com.jpoparchive.back.external.ticketlink;

import com.jpoparchive.back.external.ticketlink.dto.TicketlinkListResponse;
import com.jpoparchive.back.external.ticketlink.dto.TicketlinkNoticeDto;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;

@Component
public class TicketlinkTicketCrawler {

    private final RestClient restClient = RestClient.create();

    private static final String LIST_URL =
            "https://www.ticketlink.co.kr/help/getNoticeList";

    public TicketlinkListResponse fetchNoticeList(int page) {

        return restClient.get()
                .uri(LIST_URL
                        + "?page={page}"
                        + "&noticeCategoryCode=TICKET_OPEN"
                        + "&subCategoryId=14"
                        + "&title="
                        + "&sortCode=REGISTE_DATE", page)
                .header("Accept", "application/json")
                .retrieve()
                .body(TicketlinkListResponse.class);
    }

    public List<TicketlinkNoticeDto> crawlNoticeList(int page) {

        TicketlinkListResponse response = fetchNoticeList(page);

        if (response == null || !"0".equals(response.code())) {
            throw new IllegalStateException("티켓링크 목록 수집 실패");
        }

        if (response.result() == null
                || response.result().result() == null) {
            throw new IllegalStateException("티켓링크 응답 데이터 누락");
        }

        return response.result().result();
    }

    public List<TicketlinkNoticeDto> crawlNoticePages(int pageCount) {

        if (pageCount < 1) {
            throw new IllegalArgumentException(
                    "수집 페이지 수는 1 이상이어야 합니다.");
        }

        List<TicketlinkNoticeDto> allNotices = new ArrayList<>();

        for (int page = 1; page <= pageCount; page++) {

            List<TicketlinkNoticeDto> notices = crawlNoticeList(page);

            if (notices.isEmpty()) {
                break;
            }

            allNotices.addAll(notices);
        }

        return allNotices;
    }
}