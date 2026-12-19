package com.jpoparchive.back.concert.service;

import com.jpoparchive.back.concert.dto.response.HomeConcertResponse;
import com.jpoparchive.back.concert.dto.response.HomeSummaryResponse;
import com.jpoparchive.back.concert.dto.response.HomeTicketResponse;
import com.jpoparchive.back.concert.entity.Concert;
import com.jpoparchive.back.concert.entity.ConcertSession;
import com.jpoparchive.back.concert.entity.TicketSale;
import com.jpoparchive.back.concert.repository.ConcertArtistRepository;
import com.jpoparchive.back.concert.repository.ConcertSessionRepository;
import com.jpoparchive.back.concert.repository.TicketSaleRepository;
import com.jpoparchive.back.member.repository.FavoriteRepository;
import com.jpoparchive.back.review.repository.ReviewRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HomeSummaryServiceTest {

    @Mock private TicketSaleRepository ticketSaleRepository;
    @Mock private ConcertSessionRepository sessionRepository;
    @Mock private ConcertArtistRepository artistRepository;
    @Mock private ReviewRepository reviewRepository;
    @Mock private FavoriteRepository favoriteRepository;
    @InjectMocks private HomeSummaryService service;

    @BeforeEach
    void setUp() {
        LocalDate firstDate = LocalDate.now(ZoneId.of("Asia/Seoul")).plusDays(2);
        List<TicketSale> tickets = new ArrayList<>();
        List<ConcertSession> sessions = new ArrayList<>();

        for (int id = 1; id <= 7; id++) {
            Concert concert = new Concert();
            concert.setConcertId(id);
            LocalDate date = firstDate.plusDays(id);

            TicketSale ticket = new TicketSale();
            ticket.setConcert(concert);
            ticket.setStartAt(date.atStartOfDay());
            tickets.add(ticket);

            ConcertSession session = new ConcertSession();
            session.setConcert(concert);
            session.setConcertDate(date);
            sessions.add(session);
        }

        when(ticketSaleRepository.findByStartAtGreaterThanEqualOrderByStartAtAsc(any()))
                .thenReturn(tickets);
        when(sessionRepository.findByConcertDateGreaterThanEqualOrderByConcertDateAscStartTimeAsc(any()))
                .thenReturn(sessions);
    }

    @Test
    void showsOnlyFavoritesEvenWhenTheyFallOutsideTheFirstFiveByDate() {
        when(favoriteRepository.findArtistIdsByMemberId(42L)).thenReturn(List.of("favorite-artist"));
        when(artistRepository.findConcertIdsByArtistIds(List.of("favorite-artist")))
                .thenReturn(List.of(7, 6));

        HomeSummaryResponse summary = service.getHomeSummary(42L);

        assertThat(summary.tickets()).extracting(HomeTicketResponse::concertId).containsExactly(6, 7);
        assertThat(summary.concerts()).extracting(HomeConcertResponse::concertId).containsExactly(6, 7);
        assertThat(summary.tickets()).extracting(HomeTicketResponse::isFavorite)
                .containsExactly(true, true);
        assertThat(summary.concerts()).extracting(HomeConcertResponse::isFavorite)
                .containsExactly(true, true);
    }

    @Test
    void memberWithoutFavoritesSeesEmptyLists() {
        when(favoriteRepository.findArtistIdsByMemberId(42L)).thenReturn(List.of());

        HomeSummaryResponse summary = service.getHomeSummary(42L);

        assertThat(summary.tickets()).isEmpty();
        assertThat(summary.concerts()).isEmpty();
    }

    @Test
    void guestSeesTheEarliestFiveItems() {
        HomeSummaryResponse summary = service.getHomeSummary(null);

        assertThat(summary.tickets()).extracting(HomeTicketResponse::concertId).containsExactly(1, 2, 3, 4, 5);
        assertThat(summary.concerts()).extracting(HomeConcertResponse::concertId).containsExactly(1, 2, 3, 4, 5);
        verifyNoInteractions(favoriteRepository);
    }
}
