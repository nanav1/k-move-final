package com.jpoparchive.back.admin.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.concert.entity.Concert;
import com.jpoparchive.back.concert.entity.ConcertArtist;
import com.jpoparchive.back.concert.repository.ConcertArtistRepository;
import com.jpoparchive.back.concert.repository.ConcertRepository;
import com.jpoparchive.back.concert.util.ConcertStatusResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminConcertQueryService {

    private final ConcertRepository concertRepository;
    private final ConcertArtistRepository artistRepository;

    public ListResponse getConcerts(String filter) {
        if (!"ALL".equals(filter) && !"UNLINKED".equals(filter)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST);
        }

        List<Concert> concerts = concertRepository.findAll(
                Sort.by(Sort.Order.desc("periodStart"), Sort.Order.desc("concertId"))
        );

        Map<Integer, List<ConcertArtist>> artistsByConcert = artistRepository
                .findAll(Sort.by("concertArtistId"))
                .stream()
                .collect(Collectors.groupingBy(
                        artist -> artist.getConcert().getConcertId()
                ));

        List<Item> allItems = concerts.stream()
                .map(concert -> toItem(
                        concert,
                        artistsByConcert.getOrDefault(concert.getConcertId(), List.of())
                ))
                .toList();

        List<Item> unlinkedItems = allItems.stream()
                .filter(item -> "UNLINKED".equals(item.linkStatus()))
                .toList();

        return new ListResponse(
                "UNLINKED".equals(filter) ? unlinkedItems : allItems,
                allItems.size(),
                unlinkedItems.size()
        );
    }

    private Item toItem(Concert concert, List<ConcertArtist> artists) {
        boolean linked = !artists.isEmpty() && artists.stream().allMatch(artist ->
                "LINKED".equals(artist.getLinkStatus())
                        && artist.getArtistId() != null
                        && !artist.getArtistId().isBlank()
        );

        return new Item(
                concert.getConcertId(),
                concert.getName(),
                artists.stream()
                        .map(artist -> new Artist(artist.getArtistId(), artist.getArtistName()))
                        .toList(),
                concert.getPeriodStart(),
                concert.getPeriodEnd(),
                concert.getVenueName(),
                ConcertStatusResolver.resolveConcert(
                        concert.getStatus(), concert.getPeriodStart(), concert.getPeriodEnd()
                ),
                linked ? "LINKED" : "UNLINKED"
        );
    }

    public record ListResponse(List<Item> items, int totalCount, int unlinkedCount) {}

    public record Item(
            Integer concertId,
            String title,
            List<Artist> artists,
            LocalDate startDate,
            LocalDate endDate,
            String venue,
            String status,
            String linkStatus
    ) {}

    public record Artist(String artistId, String name) {}
}