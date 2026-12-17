package com.jpoparchive.back.external.nol;

import com.jpoparchive.back.external.nol.dto.NolNoticeDto;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;

class NolRscParserTest {

    private final NolRscParser parser = new NolRscParser();
    private final NolDetailParser detailParser =
            new NolDetailParser();

    private final NolDateParser dateParser =
            new NolDateParser();

    private final NolPriceParser priceParser =
            new NolPriceParser();

    private final NolArtistParser artistParser =
            new NolArtistParser(detailParser);

    private final NolConcertMapper concertMapper =
            new NolConcertMapper(
                    detailParser,
                    dateParser,
                    priceParser,
                    artistParser
            );

    @Test
    void parseNoticeListTest() throws Exception {

        String html = Files.readString(
                Path.of("nol-upcoming.html")
        );

        List<NolNoticeDto> notices =
                parser.parseNoticeList(html);

        System.out.println("전체 수집 건수: " + notices.size());

        for (NolNoticeDto notice : notices) {

            System.out.println("--------------------");
            System.out.println("공지 ID: " + notice.id());
            System.out.println("상품 ID: " + notice.goodsCode());
            System.out.println("공연명: " + notice.title());
            System.out.println("공연 장소: " + notice.venueName());
            System.out.println("공연 시작일: " + notice.goodsStartDate());
            System.out.println("공연 종료일: " + notice.goodsEndDate());
            System.out.println("예매 일정: " + notice.ticketDates());
            System.out.println("공연 상세: " + notice.goodsInfo());
            System.out.println("출연진 정보: " + notice.castingInfo());
            System.out.println(
                    "일시 추출: "
                            + detailParser.extractDateInfo(notice.goodsInfo())
            );

            System.out.println(
                    "가격 추출: "
                            + detailParser.extractPriceInfo(notice.goodsInfo())
            );
            System.out.println("회차 변환: " +
                    dateParser.parseSessions(
                            detailParser.extractDateInfo(notice.goodsInfo()),
                            notice.goodsStartDate(),
                            notice.goodsEndDate()
                    )
            );

            System.out.println("가격 변환: " +
                    priceParser.parseSeatPrices(
                            detailParser.extractPriceInfo(notice.goodsInfo())
                    )
            );

            System.out.println("출연진 변환: " +
                    artistParser.parseArtists(notice.castingInfo())
            );

            System.out.println(
                    "공통 DTO: "
                            + concertMapper.toCollectionDto(notice)
            );
        }

        assertFalse(notices.isEmpty());
    }
}