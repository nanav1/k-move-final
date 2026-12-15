package com.jpoparchive.back.archive.service;

import com.jpoparchive.back.archive.dto.ArchiveResponse;
import com.jpoparchive.back.archive.repository.ArchiveRepository;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;

import com.jpoparchive.back.member.security.MemberPrincipal;

import com.jpoparchive.back.review.entity.Review;
import com.jpoparchive.back.review.entity.ReviewType;

import com.jpoparchive.back.review.repository.ReviewRepository;
import com.jpoparchive.back.review.repository.RelatedReviewRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ArchiveService {

    private final ArchiveRepository archiveRepository;

    private final ReviewRepository reviewRepository;

    private final RelatedReviewRepository relatedRepository;


    // 1. 개인 활동 통계
    public ArchiveResponse.Stats getStats(
            MemberPrincipal principal
    ) {

        Long memberId = requireMemberId(principal);

        boolean favoriteReady =
                ready("favorites");

        boolean recordReady =
                ready("reviews");

        boolean attendedReady =
                ready("reviews", "review_sessions");

        boolean upcomingReady =
                ready(
                        "favorites",
                        "concerts",
                        "concert_sessions",
                        "concert_artists"
                );


        Long favoriteCount = favoriteReady
                ? archiveRepository.countFavorites(
                memberId)
                : null;

        Long recordCount = recordReady
                ? archiveRepository.countRecords(
                memberId)
                : null;

        Long attendedCount = attendedReady
                ? archiveRepository.countAttended(
                memberId)
                : null;

        Long upcomingCount = upcomingReady
                ? archiveRepository.countUpcoming(
                memberId)
                : null;


        return new ArchiveResponse.Stats(

                favoriteCount,

                recordCount,

                upcomingCount,

                attendedCount,

                !favoriteReady
                        || !recordReady
                        || !attendedReady
                        || !upcomingReady
        );
    }


    // 2. 예정 공연 및 예매 일정 조회
    public ArchiveResponse.Upcoming getUpcoming(
            MemberPrincipal principal
    ) {

        Long memberId = requireMemberId(principal);

        boolean concertReady = ready(
                "favorites",
                "artists",
                "concerts",
                "concert_artists",
                "concert_sessions"
        );

        boolean ticketReady = concertReady
                && ready("ticket_sales");


        List<ArchiveResponse.UpcomingConcert>
                concerts = concertReady

                ? archiveRepository
                .findUpcomingConcerts(memberId)

                : List.of();


        List<ArchiveResponse.UpcomingTicket>
                tickets = ticketReady

                ? archiveRepository
                .findUpcomingTickets(memberId)

                : List.of();


        return new ArchiveResponse.Upcoming(

                concerts,

                tickets,

                !concertReady || !ticketReady
        );
    }


    // 3. 나의 기록 조회
    public ArchiveResponse.Records getRecords(

            MemberPrincipal principal,

            String type,

            String keyword,

            Boolean isPublic,

            LocalDate fromDate,

            LocalDate toDate,

            String sort
    ) {

        Long memberId = requireMemberId(principal);


        // 기본 검색 조건
        String reviewType =
                type == null
                        ? "ALL"
                        : type.trim().toUpperCase(
                        Locale.ROOT
                );


        String sortType =
                sort == null
                        ? "LATEST"
                        : sort.trim().toUpperCase(
                        Locale.ROOT
                );


        // 요청값 검증
        validateFilters(
                reviewType,
                fromDate,
                toDate,
                sortType
        );


        String searchKeyword =
                keyword == null
                        ? ""
                        : keyword.trim().toLowerCase(
                        Locale.ROOT
                );


        if (searchKeyword.length() > 200) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }


        boolean concertReady = ready(
                "concerts",
                "concert_sessions",
                "review_sessions"
        );

        boolean concertArtistsReady = ready(
                "concert_artists",
                "artists"
        );

        boolean albumReady = ready("albums");

        boolean songReady = ready("songs");

        boolean songBlocksReady = ready(
                "review_song_reviews",
                "songs",
                "album_tracks",
                "setlist_tracks"
        );


        // 본인이 작성한 기록만 가져오기
        List<Review> reviews =
                reviewRepository.findAllByMember_Id(
                        memberId
                );


        List<ArchiveResponse.RecordItem> result =
                new ArrayList<>();


        boolean partial = false;


        for (Review review : reviews) {

            // 기록 유형 필터링
            if (!"ALL".equals(reviewType)
                    && !review.getReviewType()
                    .name()
                    .equals(reviewType)) {

                continue;
            }


            // 공개 여부 필터링
            if (isPublic != null
                    && isPublic
                    != review.isPublicVisible()) {

                continue;
            }


            String targetName = null;

            String imageUrl = null;

            Integer concertId = null;

            List<LocalDate> attendedDates =
                    new ArrayList<>();

            List<String> artistNames =
                    new ArrayList<>();

            List<String> searchValues =
                    new ArrayList<>();

            searchValues.add(review.getTitle());


            // 공연·앨범·곡 정보 연결
            switch (review.getReviewType()) {

                case CONCERT -> {

                    if (concertReady) {

                        List<ArchiveRepository.ConcertTarget>
                                targets =
                                archiveRepository
                                        .findConcertTargets(
                                                review
                                        );

                        if (!targets.isEmpty()) {

                            ArchiveRepository.ConcertTarget
                                    first = targets.get(0);

                            concertId =
                                    first.concertId();

                            targetName = first.title();

                            imageUrl = first.imageUrl();


                            attendedDates = targets.stream()

                                    .map(
                                            ArchiveRepository
                                                    .ConcertTarget
                                                    ::concertDate
                                    )

                                    .distinct()

                                    .sorted()

                                    .toList();


                            if (concertArtistsReady) {

                                artistNames.addAll(
                                        archiveRepository
                                                .findConcertArtists(
                                                        concertId
                                                )
                                );

                            } else {
                                partial = true;
                            }

                        } else {
                            partial = true;
                        }

                    } else {
                        partial = true;
                    }
                }


                case ALBUM -> {

                    if (albumReady) {

                        ArchiveRepository.MusicTarget
                                album =
                                archiveRepository
                                        .findAlbum(
                                                review.getAlbumId()
                                        );

                        if (album != null) {

                            targetName = album.title();

                            imageUrl = album.imageUrl();

                            artistNames.addAll(
                                    album.artistNames()
                            );

                        } else {
                            partial = true;
                        }

                    } else {
                        partial = true;
                    }
                }


                case SONG -> {

                    if (songReady) {

                        ArchiveRepository.MusicTarget
                                song =
                                archiveRepository
                                        .findSong(
                                                review.getSongId()
                                        );

                        if (song != null) {

                            targetName = song.title();

                            imageUrl = song.imageUrl();

                            artistNames.addAll(
                                    song.artistNames()
                            );

                            searchValues.add(
                                    archiveRepository
                                            .findSongKoreanName(
                                                    review.getSongId()
                                            )
                            );

                        } else {
                            partial = true;
                        }

                    } else {
                        partial = true;
                    }
                }
            }


            // 공연명·앨범명·곡명·아티스트명 검색
            searchValues.add(targetName);

            searchValues.addAll(artistNames);


            // 공연·앨범 속 곡별 감상 검색
            if (review.getReviewType()
                    != ReviewType.SONG) {

                if (songBlocksReady) {

                    searchValues.addAll(
                            archiveRepository
                                    .findRelatedSongNames(
                                            review.getReviewId()
                                    )
                    );

                } else if (!searchKeyword.isEmpty()) {

                    partial = true;
                }
            }


            // 검색어 필터링
            if (!searchKeyword.isEmpty()) {

                boolean matched =
                        searchValues.stream()

                                .filter(Objects::nonNull)

                                .anyMatch(value ->
                                        value.toLowerCase(
                                                Locale.ROOT
                                        ).contains(
                                                searchKeyword
                                        )
                                );

                if (!matched) {
                    continue;
                }
            }


            // 관람일 필터링
            if (fromDate != null || toDate != null) {

                boolean matchedDate =
                        attendedDates.stream()
                                .anyMatch(date ->

                                        (fromDate == null
                                                || !date.isBefore(
                                                fromDate))

                                                &&

                                                (toDate == null
                                                        || !date.isAfter(
                                                        toDate))
                                );

                if (!matchedDate) {
                    continue;
                }
            }


            // 응답 데이터 생성
            result.add(
                    new ArchiveResponse.RecordItem(

                            review.getReviewId(),

                            review.getReviewType(),

                            review.getTitle(),

                            targetName,

                            imageUrl,

                            artistNames,

                            concertId,

                            review.getAlbumId(),

                            review.getSongId(),

                            attendedDates,

                            review.isPublicVisible(),

                            review.getCreatedAt(),

                            review.getUpdatedAt()
                    )
            );
        }


        // 기록 정렬
        sortRecords(result, sortType);


        return new ArchiveResponse.Records(

                result,

                result.size(),

                partial
        );
    }


    // 기록 정렬
    private void sortRecords(

            List<ArchiveResponse.RecordItem> records,

            String sort
    ) {

        Comparator<ArchiveResponse.RecordItem>
                comparator = switch (sort) {

            // 오래된 작성순
            case "OLDEST" ->
                    Comparator.comparing(
                            ArchiveResponse.RecordItem
                                    ::createdAt
                    );


            // 최근 관람일순
            case "ATTENDED_LATEST" ->
                    Comparator.comparing(

                            this::latestAttendedDate,

                            Comparator.nullsLast(
                                    Comparator.reverseOrder()
                            )
                    );


            // 오래된 관람일순
            case "ATTENDED_OLDEST" ->
                    Comparator.comparing(

                            this::earliestAttendedDate,

                            Comparator.nullsLast(
                                    Comparator.naturalOrder()
                            )
                    );


            // 최근 작성순
            default ->
                    Comparator.comparing(
                            ArchiveResponse.RecordItem
                                    ::createdAt
                    ).reversed();
        };


        records.sort(
                comparator.thenComparing(
                        ArchiveResponse.RecordItem
                                ::reviewId,

                        Comparator.reverseOrder()
                )
        );
    }


    // 가장 최근 관람일
    private LocalDate latestAttendedDate(
            ArchiveResponse.RecordItem record
    ) {

        return record.attendedDates()
                .stream()
                .max(Comparator.naturalOrder())
                .orElse(null);
    }


    // 가장 오래된 관람일
    private LocalDate earliestAttendedDate(
            ArchiveResponse.RecordItem record
    ) {

        return record.attendedDates()
                .stream()
                .min(Comparator.naturalOrder())
                .orElse(null);
    }


    // 요청값 검증
    private void validateFilters(

            String type,

            LocalDate fromDate,

            LocalDate toDate,

            String sort
    ) {

        if (!Set.of(
                "ALL", "CONCERT",
                "ALBUM", "SONG"
        ).contains(type)) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }


        if (!Set.of(
                "LATEST",
                "OLDEST",
                "ATTENDED_LATEST",
                "ATTENDED_OLDEST"
        ).contains(sort)) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }


        // 관람일 필터 및 정렬은 공연 후기만 허용
        if ((fromDate != null
                || toDate != null
                || sort.startsWith("ATTENDED_"))

                && !"CONCERT".equals(type)) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }


        if (fromDate != null
                && toDate != null
                && fromDate.isAfter(toDate)) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }
    }


    // 로그인 회원 ID 확인
    private Long requireMemberId(
            MemberPrincipal principal
    ) {

        if (principal == null
                || principal.id() == null) {

            throw new BusinessException(
                    ErrorCode.UNAUTHORIZED
            );
        }

        return principal.id();
    }


    // DB 테이블 존재 여부 확인
    private boolean ready(String... tables) {

        for (String table : tables) {

            if (!relatedRepository
                    .tableReady(table)) {

                return false;
            }
        }

        return true;
    }
}