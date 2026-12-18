package com.jpoparchive.back.concert.service;

import com.jpoparchive.back.concert.client.SetlistClient;
import com.jpoparchive.back.concert.dto.*;

import org.springframework.stereotype.Service;

import com.jpoparchive.back.concert.repository.ExternalConcertImportRepository;
import com.jpoparchive.back.concert.util.ConcertStatusResolver;

import com.jpoparchive.back.concert.dto.response.ConcertDetailResponse;
import com.jpoparchive.back.concert.dto.response.ConcertInfoResponse;
import com.jpoparchive.back.concert.dto.response.ConcertSessionResponse;
import com.jpoparchive.back.concert.dto.response.ConcertArtistResponse;
import com.jpoparchive.back.concert.dto.response.ConcertSourceResponse;

import java.util.Optional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import java.util.Map;
import java.util.Objects;

@Service
public class SetlistService {

    private final SetlistClient setlistClient;
    private final ExternalConcertImportRepository importRepository;
    private final ConcertQueryService concertQueryService;

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private final SetlistSongLinkService setlistSongLinkService;

    public SetlistService(
            SetlistClient setlistClient,
            ExternalConcertImportRepository importRepository,
            ConcertQueryService concertQueryService,
            SetlistSongLinkService setlistSongLinkService
    ) {
        this.setlistClient = setlistClient;
        this.importRepository = importRepository;
        this.concertQueryService = concertQueryService;
        this.setlistSongLinkService = setlistSongLinkService;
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

        // 1. 기존 DB 등록 여부 확인
        Optional<ExternalConcertImportResponse> imported =
                importRepository.findImportedConcert(setlistId);


        // 2. 등록된 공연은 공통 DB 조회 Service 사용
        if (imported.isPresent()) {

            return concertQueryService.getConcertDetail(
                    imported.get().concertId()
            );
        }


        // 3. 미등록 공연은 외부 API 조회
        SetlistResponse.Setlist setlist =
                setlistClient.getSetlist(setlistId);

        ConcertResponse concert =
                toConcert(setlist);


        // 4. 공통 공연 정보 DTO 변환
        ConcertInfoResponse concertInfo =
                new ConcertInfoResponse(

                        null,
                        "external:" + setlistId,
                        concert.title(),

                        concert.artists().stream()
                                .map(artist ->
                                        new ConcertArtistResponse(
                                                artist.artistId(),
                                                artist.name()
                                        )
                                )
                                .toList(),

                        concert.venue(),
                        concert.imageUrl(),
                        concert.status(),

                        "setlist.fm",
                        concert.sourceUrl(),

                        concert.concertDate(),
                        concert.concertDate(),

                        setlistId,
                        concert.city(),
                        concert.countryCode(),
                        concert.country()
                );


        // 5. 공연 회차 정보
        ConcertSessionResponse session =
                new ConcertSessionResponse(

                        null,
                        setlistId,
                        1,
                        true,
                        concert.concertDate(),
                        null,
                        concert.status(),
                        false
                );


        // 6. 세트리스트 변환
        List<SetlistSongResponse> songs =
                toSongs(setlist);

        ConcertSetlistResponse concertSetlist =
                new ConcertSetlistResponse(

                        null,
                        setlistId,

                        songs.isEmpty()
                                ? "NOT_FOUND"
                                : "AVAILABLE",

                        songs
                );


        // 7. 공통 공연 상세 응답 반환
        return new ConcertDetailResponse(

                concertInfo,
                List.of(session),

                List.of(),
                List.of(),

                List.of(
                        new ConcertSourceResponse(
                                "setlist.fm",
                                concert.sourceUrl()
                        )
                ),

                concertSetlist
        );
    }


    // 외부 공연 정보를 내부 응답 DTO로 변환
    ConcertResponse toConcert(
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
                ConcertStatusResolver.resolveConcert(
                        null,
                        concertDate,
                        concertDate
                );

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

        // 커버곡을 제외한 세트리스트 곡명 추출
        List<String> titles = setlist.sets().set().stream()
                .filter(Objects::nonNull)
                .filter(section -> section.song() != null)
                .flatMap(section -> section.song().stream())
                .filter(Objects::nonNull)
                .filter(song -> song.cover() == null)
                .map(SetlistResponse.Song::name)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        // 기존 DB 매칭 결과 재사용
        Map<String, String> storedSongs =
                setlistSongLinkService.resolveStoredSongs(
                        titles,
                        setlist.artist().mbid()
                );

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
                                null,
                                position++,
                                song.cover() == null
                                        ? storedSongs.get(song.name())
                                        : null,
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