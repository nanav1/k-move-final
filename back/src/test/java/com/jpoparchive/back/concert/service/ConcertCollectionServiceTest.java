package com.jpoparchive.back.concert.service;

import com.jpoparchive.back.concert.dto.collection.ConcertCollectionDto;
import com.jpoparchive.back.external.nol.NolTicketCrawler;
import com.jpoparchive.back.external.nol.NolRscParser;
import com.jpoparchive.back.external.nol.NolConcertMapper;
import com.jpoparchive.back.external.nol.dto.NolNoticeDto;

import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConcertCollectionServiceTest {

    @Mock
    private NolTicketCrawler nolCrawler;

    @Mock
    private NolRscParser nolParser;

    @Mock
    private NolConcertMapper nolMapper;

    @Mock
    private ConcertSaveService saveService;

    @InjectMocks
    private ConcertCollectionService collectionService;

    @Test
    void collectNolTest() {

        String html = "<html>테스트 데이터</html>";

        NolNoticeDto notice = mock(NolNoticeDto.class);

        ConcertCollectionDto dto =
                mock(ConcertCollectionDto.class);

        when(nolCrawler.fetchNoticeHtml())
                .thenReturn(html);

        when(nolParser.parseNoticeList(html))
                .thenReturn(List.of(notice));

        when(nolMapper.toCollectionDto(notice))
                .thenReturn(dto);

        when(saveService.save(dto))
                .thenReturn(1);

        collectionService.collectNol();

        verify(nolCrawler).fetchNoticeHtml();
        verify(nolParser).parseNoticeList(html);
        verify(nolMapper).toCollectionDto(notice);
        verify(saveService).save(dto);

        System.out.println("NOL 수집 연결 테스트 성공");
    }
}