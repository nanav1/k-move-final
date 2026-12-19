package com.jpoparchive.back.external.melon;

import com.jpoparchive.back.external.melon.dto.MelonNoticeDetailDto;
import com.jpoparchive.back.external.melon.dto.MelonNoticeDto;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;

@Component
public class MelonTicketCrawler {


    private  final RestClient restClient = RestClient.create();

    private final MelonTicketParser parser;

    public MelonTicketCrawler(MelonTicketParser parser) {
        this.parser = parser;
    }

    public String fetchNoticeList(int pageIndex) {
        return restClient.post()
                .uri("https://ticket.melon.com/csoon/ajax/listTicketOpen.htm")
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("X-Requested-With", "XMLHttpRequest")
                .header("Referer", "https://ticket.melon.com/csoon/index.htm")
                .header("User-Agent", "Mozilla/5.0")
                .body("orderType=0&pageIndex=" + pageIndex
                        + "&schGcode=GENRE_CON_ALL&schText=")
                .retrieve()
                .body(String.class);
    }

    public List<MelonNoticeDto> crawlNoticeList(int pageIndex) {

        String html = fetchNoticeList(pageIndex);

        return parser.parseNoticeList(html);
    }

    public List<MelonNoticeDto> crawlNoticePages(int pageCount) {

        List<MelonNoticeDto> allNotices = new ArrayList<>();

        for (int i = 0; i < pageCount; i++) {

            int pageIndex = i * 10 + 1;

            List<MelonNoticeDto> notices = crawlNoticeList(pageIndex);

            if (notices.isEmpty()) {
                break;
            }

            allNotices.addAll(notices);
        }

        return allNotices;
    }

    public String fetchNoticeDetail(String externalNoticeId) {

        return restClient.get()
                .uri("https://ticket.melon.com/csoon/detail.htm?csoonId={id}",
                        externalNoticeId)
                .header("User-Agent", "Mozilla/5.0")
                .header("Referer", "https://ticket.melon.com/csoon/index.htm")
                .retrieve()
                .body(String.class);
    }

    public MelonNoticeDetailDto crawlNoticeDetail(String externalNoticeId) {

        String html = fetchNoticeDetail(externalNoticeId);

        return parser.parseNoticeDetail(externalNoticeId, html);
    }

}
