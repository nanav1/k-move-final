package com.jpoparchive.back.concert.service;

import com.jpoparchive.back.concert.client.SetlistClient;
import com.jpoparchive.back.concert.dto.*;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import com.jpoparchive.back.concert.repository.ConcertRepository;
import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;

@Service
public class ConcertService {

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private final SetlistClient setlistClient;
    private final ConcertRepository concertRepository;

    public ConcertService(
            SetlistClient setlistClient,
            ConcertRepository concertRepository
    ) {
        this.setlistClient = setlistClient;
        this.concertRepository = concertRepository;
    }
    // 아티스트별 외부 공연 목록 조회
    public ConcertListResponse getArtistConcerts(
            String mbid,
            int page,
            int limit
    ) {
        SetlistResponse response =
                setlistClient.getArtistSetlists(mbid, page);

        List<ConcertResponse> items = new ArrayList<>();

        if (response.setlist() != null) {
            for (SetlistResponse.Setlist setlist : response.setlist()) {

                if (items.size() >= limit) {
                    break;
                }

                items.add(toConcert(setlist));
            }
        }

        boolean hasMore =
                (long) response.page() * response.itemsPerPage()
                        < response.total()
                        || (response.setlist() != null
                        && response.setlist().size() > limit);

        return new ConcertListResponse(
                items,
                response.page(),
                response.total(),
                hasMore
        );
    }

    // 외부 공연 상세 조회
    public ConcertDetailResponse getExternalConcertDetail(
            String setlistId
    ) {
        SetlistResponse.Setlist setlist =
                setlistClient.getSetlist(setlistId);

        ConcertResponse concert = toConcert(setlist);

        ConcertSessionResponse session =
                new ConcertSessionResponse(
                        null,
                        setlist.id(),
                        1,
                        concert.concertDate(),
                        null,
                        concert.status()
                );

        List<SetlistSongResponse> songs = toSongs(setlist);

        ConcertSetlistResponse setlistData =
                new ConcertSetlistResponse(
                        null,
                        setlist.id(),
                        songs.isEmpty() ? "NOT_FOUND" : "AVAILABLE",
                        songs
                );

        return new ConcertDetailResponse(
                concert,
                List.of(session),
                setlistData,
                List.of(),
                List.of(),
                List.of()
        );
    }

    // 외부 공연 데이터 변환
    private ConcertResponse toConcert(
            SetlistResponse.Setlist setlist
    ) {
        String artistName = setlist.artist().name();

        String title = setlist.tour() != null
                && setlist.tour().name() != null
                && !setlist.tour().name().isBlank()
                ? setlist.tour().name()
                : artistName + " Live";

        LocalDate date = convertDate(setlist.eventDate());

        String status = date.isAfter(LocalDate.now())
                ? "UPCOMING" : "ENDED";

        SetlistResponse.Venue venue = setlist.venue();

        SetlistResponse.City city =
                venue != null ? venue.city() : null;

        SetlistResponse.Country country =
                city != null ? city.country() : null;

        return new ConcertResponse(
                null,
                setlist.id(),
                title,
                setlist.artist().mbid(),
                artistName,
                date,
                venue != null ? venue.name() : null,
                city != null ? city.name() : null,
                country != null ? country.code() : null,
                country != null ? country.name() : null,
                null,
                null,
                setlist.url(),
                status,
                List.of(
                        new ConcertResponse.ArtistSummary(
                                setlist.artist().mbid(),
                                artistName
                        )
                )
        );
    }

    // 셋리스트 곡 목록 변환
    private List<SetlistSongResponse> toSongs(
            SetlistResponse.Setlist setlist
    ) {
        List<SetlistSongResponse> items = new ArrayList<>();

        if (setlist.sets() == null
                || setlist.sets().set() == null) {
            return items;
        }

        int position = 1;

        for (SetlistResponse.ConcertSet concertSet
                : setlist.sets().set()) {

            if (concertSet.song() == null) {
                continue;
            }

            for (SetlistResponse.Song song : concertSet.song()) {

                items.add(new SetlistSongResponse(
                        position++,
                        null,
                        song.name(),
                        song.info(),
                        concertSet.encore(),
                        Boolean.TRUE.equals(song.tape()),
                        song.cover() != null
                                ? song.cover().name() : null
                ));
            }
        }

        return items;
    }

    // 공연 날짜 변환
    private LocalDate convertDate(String date) {
        return LocalDate.parse(date, DATE_FORMATTER);
    }

    // DB에 등록된 아티스트별 공연 목록 조회
    public ConcertListResponse getDomesticArtistConcerts(
            String artistId,
            boolean upcoming,
            int page,
            int limit
    ) {
        long offset = (long) (page - 1) * limit;

        List<ConcertResponse> items = concertRepository
                .findArtistConcerts(
                        artistId,
                        upcoming,
                        limit,
                        offset
                )
                .stream()
                .map(row -> toDomesticConcert(row, artistId))
                .toList();

        int total = concertRepository.countArtistConcerts(
                artistId,
                upcoming
        );

        return new ConcertListResponse(
                items,
                page,
                total,
                offset + items.size() < total
        );
    }

    // DB에 등록된 공연 상세 조회
    public ConcertDetailResponse getDomesticConcertDetail(
            Long concertId
    ) {
        ConcertRepository.ConcertRow row =
                concertRepository.findConcert(concertId)
                        .orElseThrow(() ->
                                new BusinessException(
                                        ErrorCode.NOT_FOUND
                                )
                        );

        ConcertResponse concert =
                toDomesticConcert(row, null);

        List<ConcertSessionResponse> sessions =
                new ArrayList<>();

        int sessionNumber = 1;

        for (ConcertRepository.SessionRow session
                : concertRepository.findSessions(concertId)) {

            sessions.add(new ConcertSessionResponse(
                    session.sessionId(),
                    null,
                    sessionNumber++,
                    session.concertDate(),
                    session.startTime(),
                    session.status()
            ));
        }

        return new ConcertDetailResponse(
                concert,
                sessions,
                null,
                List.of(),
                List.of(),
                List.of()
        );
    }

    // 국내 공연 데이터를 공통 응답 DTO로 변환
    private ConcertResponse toDomesticConcert(
            ConcertRepository.ConcertRow row,
            String preferredArtistId
    ) {
        List<ConcertRepository.ArtistRow> artists =
                concertRepository.findArtists(row.concertId());

        ConcertRepository.ArtistRow mainArtist = artists.stream()
                .filter(artist ->
                        preferredArtistId != null
                                && preferredArtistId.equals(artist.artistId())
                )
                .findFirst()
                .orElse(artists.isEmpty() ? null : artists.get(0));

        List<ConcertResponse.ArtistSummary> artistSummaries =
                artists.stream()
                        .map(artist ->
                                new ConcertResponse.ArtistSummary(
                                        artist.artistId(),
                                        artist.name()
                                )
                        )
                        .toList();

        return new ConcertResponse(
                row.concertId(),
                null,
                row.title(),
                mainArtist != null ? mainArtist.artistId() : null,
                mainArtist != null ? mainArtist.name() : null,
                row.concertDate(),
                row.venue(),
                row.region(),
                null,
                null,
                row.imageUrl(),
                mainArtist != null ? mainArtist.imageUrl() : null,
                null,
                row.status(),
                artistSummaries
        );
    }
}