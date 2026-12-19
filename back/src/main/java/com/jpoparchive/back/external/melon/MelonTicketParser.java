package com.jpoparchive.back.external.melon;

import com.jpoparchive.back.external.melon.dto.*;
import com.jpoparchive.back.external.melon.parser.MelonDateParser;
import com.jpoparchive.back.external.melon.parser.MelonPriceParser;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Component
public class MelonTicketParser {

    private static final Pattern PRODUCT_ID = Pattern.compile(
            "bannerLanding\\s*\\(\\s*['\"]TD['\"]\\s*,\\s*['\"]?(\\d+)['\"]?\\s*\\)"
    );

    private final MelonDateParser dateParser;
    private final MelonPriceParser priceParser;

    public MelonTicketParser(
            MelonDateParser dateParser,
            MelonPriceParser priceParser
    ) {
        this.dateParser = dateParser;
        this.priceParser = priceParser;
    }

    public List<MelonNoticeDto> parseNoticeList(String html) {

        Document document = Jsoup.parse(
                html,
                "https://ticket.melon.com/csoon/index.htm"
        );

        Elements items = document.select("ul.list_ticket_cont > li");

        List<MelonNoticeDto> notices = new ArrayList<>();

        for (Element item : items) {

            Element titleElement = item.selectFirst(".link_consert a.tit");

            if (titleElement == null) {
                continue;
            }

            String title = titleElement.text();
            String originalUrl = titleElement.absUrl("href");

            if (originalUrl.isBlank()) {
                continue;
            }

            String externalNoticeId = UriComponentsBuilder
                    .fromUri(URI.create(originalUrl))
                    .build()
                    .getQueryParams()
                    .getFirst("csoonId");

            if (externalNoticeId == null || externalNoticeId.isBlank()) {
                continue;
            }

            String date = item.select(".ticket_data .date").text();

            String imageUrl = item.select("a.poster img")
                    .attr("abs:src");

            String registeredDate = item.select(".register_info dd.txt_date")
                    .text();

            MelonNoticeDto notice = new MelonNoticeDto(
                    externalNoticeId,
                    title,
                    date,
                    originalUrl,
                    imageUrl,
                    registeredDate
            );

            notices.add(notice);
        }

        return notices;
    }

    public MelonNoticeDetailDto parseNoticeDetail(
            String externalNoticeId,
            String html) {

        String originalUrl =
                "https://ticket.melon.com/csoon/detail.htm?csoonId="
                        + externalNoticeId;

        Document document = Jsoup.parse(html, originalUrl);

        String concertTitle = document
                .select(".list_schedule .tit_consert")
                .text();

        String imageUrl = document
                .select("meta[property=og:image]")
                .attr("content");

        List<String> artists = document
                .select(".list_artist .singer")
                .eachText();

        Element basicInfoElement =
                document.selectFirst(".box_concert_time .data_txt");

        String basicInfo = basicInfoElement != null
                ? basicInfoElement.wholeText() : "";

        if (basicInfo.isBlank()) {

            Element concertInfo =
                    document.selectFirst(".concert_info_txt");

            if (concertInfo != null) {

                String description = concertInfo.wholeText();

                int start = description.indexOf("[기본정보]");

                if (start != -1) {

                    start += "[기본정보]".length();

                    int end = description.indexOf("[VIP석 안내]", start);

                    if (end != -1) {
                        basicInfo = description.substring(start, end);
                    }
                }
            }
        }

        String concertDateRaw = null;
        String venue = null;
        String ageLimit = null;
        String runningTime = null;
        String ticketPriceRaw = null;

        basicInfo = normalizeBasicInfo(basicInfo);

        String[] lines = basicInfo.split("\\R");

        boolean readingPrice = false;

        for (String line : lines) {

            line = line.trim();

            if (line.isBlank()) {
                continue;
            }

            if (line.startsWith("-")) {
                readingPrice = false;
            }

            if (line.startsWith("- 공연일시") && line.contains(":")) {
                concertDateRaw = line.split(":", 2)[1].trim();

            } else if (line.startsWith("- 공연장소") && line.contains(":")) {
                venue = line.split(":", 2)[1].trim();

            } else if (line.startsWith("- 관람등급") && line.contains(":")) {
                ageLimit = line.split(":", 2)[1].trim();

            } else if (line.startsWith("- 관람시간") && line.contains(":")) {
                runningTime = line.split(":", 2)[1].trim();

            } else if (line.startsWith("- 티켓가격") && line.contains(":")) {
                ticketPriceRaw = line.split(":", 2)[1].trim();
                readingPrice = true;

            } else if (readingPrice) {
                ticketPriceRaw = (ticketPriceRaw + " " + line).trim();
            }
        }

        List<MelonSeatPriceDto> seatPrices =
                priceParser.parseSeatPrices(ticketPriceRaw);

        List<MelonSessionDto> sessions =
                dateParser.parseSessions(concertDateRaw);

        List<MelonTicketScheduleDto> ticketSchedules =
                parseTicketSchedules(document);

        return new MelonNoticeDetailDto(
                externalNoticeId,
                extractProductId(document),
                concertTitle,
                originalUrl,
                imageUrl,
                venue,
                ageLimit,
                runningTime,
                ticketSchedules,
                artists,
                sessions,
                seatPrices
        );
    }



    private String extractProductId(Document document) {
        List<String> productIds = document.select(".box_link a[onclick]").stream()
                .map(link -> PRODUCT_ID.matcher(link.attr("onclick")))
                .filter(matcher -> matcher.find())
                .map(matcher -> matcher.group(1))
                .distinct()
                .toList();

        return productIds.size() == 1 ? productIds.get(0) : null;
    }

    private List<MelonTicketScheduleDto> parseTicketSchedules(
            Document document
    ) {

        List<MelonTicketScheduleDto> schedules = new ArrayList<>();

        Elements types = document.select(
                ".schedule_info dt.tit_type"
        );

        for (Element type : types) {

            Element date = type.nextElementSibling();

            if (date == null || !date.is("dd.txt_date")) {
                continue;
            }

            String saleType = type.text();

            String dateRaw = date.ownText();

            LocalDateTime startAt = dateParser.parseTicketOpenDate(dateRaw);

            if (startAt == null) {
                continue;
            }

            schedules.add(new MelonTicketScheduleDto(saleType, startAt));
        }

        return schedules;
    }



    private String normalizeBasicInfo(String basicInfo) {

        if (basicInfo == null || basicInfo.isBlank()) {
            return "";
        }

        String normalized = basicInfo
                .replace('\u00A0', ' ')
                .replace('\u3000', ' ')
                .replace("▶", "-")
                .replace("▷", "-")
                .replace("관람연령", "관람등급");

        String[] labels = {
                "공연명",
                "공연제목",
                "공연일시",
                "공연장소",
                "관람등급",
                "관람시간",
                "관람형태",
                "티켓가격",
                "라인업",
                "예매처"
        };

        for (String label : labels) {

            String labelPattern = String.join(
                    "[ \\t]*",
                    label.split("")
            );

            normalized = normalized.replaceAll(
                    "-[ \\t]*" + labelPattern
                            + "[ \\t]*[:：]?[ \\t]*",
                    "\n- " + label + " : "
            );
        }

        return normalized.trim();
    }
}
