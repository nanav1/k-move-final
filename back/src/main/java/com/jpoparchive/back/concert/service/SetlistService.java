package com.jpoparchive.back.concert.service;

import com.jpoparchive.back.concert.client.SetlistClient;
import com.jpoparchive.back.concert.dto.*;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class SetlistService {

    private final SetlistClient setlistClient;

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd-MM-yyyy");

    public SetlistService(SetlistClient setlistClient) {
        this.setlistClient = setlistClient;
    }


    // 아티스트별 외부 공연 목록 조회
    public ConcertListResponse getArtistConcerts(
            String mbid,
            int page,
            int limit,
            String countryCode
    ) {
        // 국가 코드 유무에 따라 조회 방식 선택
        SetlistResponse response =
                countryCode == null || countryCode.isBlank()

                        ? setlistClient.getArtistSetlists(
                        mbid, page
                )

                        : setlistClient.searchSetlists(
                        mbid,
                        countryCode,
                        null,
                        page
                );

        List<ConcertResponse> items = new ArrayList<>();

        if (response.setlist() != null) {

            for (SetlistResponse.Setlist setlist
                    : response.setlist()) {

                if (items.size() >= limit) {
                    break;
                }

                items.add(toConcert(setlist));
            }
        }

        boolean hasMore =
                (long) page * response.itemsPerPage()
                        < response.total()
                        || (response.setlist() != null
                        && response.setlist().size() > limit);

        return new ConcertListResponse(
                items,
                page,
                response.total(),
                hasMore
        );
    }


    // 외부 공연 상세 및 세트리스트 조회
    public ConcertDetailResponse getExternalConcertDetail(
            String setlistId
    ) {
        SetlistResponse.Setlist setlist =
                setlistClient.getSetlist(setlistId);

        ConcertResponse concert = toConcert(setlist);

        // 외부 공연은 setlistId를 회차 식별자로 사용
        ConcertSessionResponse session =
                new ConcertSessionResponse(
                        null,
                        setlist.id(),
                        1,
                        concert.concertDate(),
                        null,
                        concert.status()
                );

        // 세트리스트 연주곡 변환
        List<SetlistSongResponse> songs =
                toSongs(setlist);

        ConcertSetlistResponse concertSetlist =
                new ConcertSetlistResponse(
                        null,
                        setlist.id(),
                        songs.isEmpty()
                                ? "NOT_FOUND"
                                : "AVAILABLE",
                        songs
                );

        return new ConcertDetailResponse(
                concert,
                List.of(session),
                concertSetlist,
                List.of(),
                List.of(),
                List.of()
        );
    }


    // 외부 공연 정보를 내부 응답 DTO로 변환
    private ConcertResponse toConcert(
            SetlistResponse.Setlist setlist
    ) {
        String artistId = setlist.artist().mbid();
        String artistName = setlist.artist().name();

        LocalDate concertDate =
                convertDate(setlist.eventDate());

        String title =
                setlist.tour() != null
                        && setlist.tour().name() != null
                        && !setlist.tour().name().isBlank()
                        ? setlist.tour().name()
                        : artistName + " Live";

        SetlistResponse.Venue venue = setlist.venue();

        SetlistResponse.City city =
                venue != null
                        ? venue.city()
                        : null;

        SetlistResponse.Country country =
                city != null
                        ? city.country()
                        : null;

        String status =
                concertDate.isAfter(LocalDate.now())
                        ? "UPCOMING"
                        : "ENDED";

        return new ConcertResponse(
                null,
                setlist.id(),
                title,
                artistId,
                artistName,
                concertDate,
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
                                artistId,
                                artistName
                        )
                )
        );
    }


    // 세트리스트의 곡 정보를 내부 DTO로 변환
    private List<SetlistSongResponse> toSongs(
            SetlistResponse.Setlist setlist
    ) {
        List<SetlistSongResponse> songs =
                new ArrayList<>();

        if (setlist.sets() == null
                || setlist.sets().set() == null) {

            return songs;
        }

        int position = 1;

        for (SetlistResponse.ConcertSet concertSet
                : setlist.sets().set()) {

            if (concertSet.song() == null) {
                continue;
            }

            for (SetlistResponse.Song song
                    : concertSet.song()) {

                songs.add(
                        new SetlistSongResponse(
                                position++,
                                null,
                                song.name(),
                                song.info(),
                                concertSet.encore(),
                                Boolean.TRUE.equals(song.tape()),
                                song.cover() != null
                                        ? song.cover().name()
                                        : null
                        )
                );
            }
        }

        return songs;
    }


    // setlist.fm 날짜 형식 변환
    private LocalDate convertDate(String eventDate) {

        return LocalDate.parse(
                eventDate,
                DATE_FORMATTER
        );
    }
}