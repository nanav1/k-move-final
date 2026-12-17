package com.jpoparchive.back.review.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;

import com.jpoparchive.back.member.security.MemberPrincipal;

import com.jpoparchive.back.review.dto.RelatedReviewResponse;
import com.jpoparchive.back.review.entity.Review;
import com.jpoparchive.back.review.entity.ReviewType;

import com.jpoparchive.back.review.repository.ReviewRepository;
import com.jpoparchive.back.review.repository.ReviewTargetRepository;
import com.jpoparchive.back.review.repository.RelatedReviewRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;


@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RelatedReviewService {

    private final ReviewRepository reviewRepository;

    private final ReviewTargetRepository targetRepository;

    private final RelatedReviewRepository relatedRepository;


    // 1. 공연별 후기 조회
    public RelatedReviewResponse.ListResponse getConcertReviews(

            MemberPrincipal principal,

            Integer concertId,

            String scope

    ) {

        requireTable("concerts");
        requireTable("concert_sessions");

        // 실제 공연 존재 여부 확인
        targetRepository.getConcert(concertId);

        return getRelated(
                principal,
                ReviewType.CONCERT,
                concertId,
                scope
        );
    }


    // 2. 앨범별 감상 조회
    public RelatedReviewResponse.ListResponse getAlbumReviews(

            MemberPrincipal principal,

            String albumId,

            String scope

    ) {

        requireTable("albums");

        // DB 미등록 앨범도 빈 후기 목록 조회 허용
        return getRelated(
                principal,
                ReviewType.ALBUM,
                albumId,
                scope
        );
    }


    // 3. 곡별 관련 감상 통합 조회
    public RelatedReviewResponse.ListResponse getSongReviews(

            MemberPrincipal principal,

            String songId,

            String scope

    ) {

        requireTable("songs");

        // DB 미등록 곡도 빈 후기 목록 조회 허용
        return getRelated(
                principal,
                ReviewType.SONG,
                songId,
                scope
        );
    }


    // 공통 관련 기록 조회
    private RelatedReviewResponse.ListResponse getRelated(

            MemberPrincipal principal,

            ReviewType type,

            Object targetId,

            String scope

    ) {

        // 비회원은 기본적으로 다른 회원 기록 조회
        // 로그인 회원은 기본적으로 내 기록 조회
        if (scope == null || scope.isBlank()) {

            scope = principal == null
                    ? "others"
                    : "mine";
        }


        // 조회 범위 검증
        if (!"mine".equals(scope)
                && !"others".equals(scope)) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }


        boolean mine = "mine".equals(scope);


        // 비회원은 자신의 기록을 조회할 수 없음
        if (mine && principal == null) {

            throw new BusinessException(
                    ErrorCode.UNAUTHORIZED
            );
        }


        long viewerId = principal == null
                ? -1L
                : principal.id();


        // 곡별 감상 테이블 존재 여부 확인
        boolean songBlocksReady =
                type != ReviewType.SONG
                        || relatedRepository.tableReady(
                        "review_song_reviews"
                );


        // 좋아요 테이블 존재 여부 확인
        boolean likesReady =
                relatedRepository.tableReady(
                        "review_likes"
                );


        // 댓글 테이블 존재 여부 확인
        boolean commentsReady =
                relatedRepository.tableReady(
                        "comments"
                );


        // 관련 후기 ID 및 곡별 감상 조회
        List<RelatedReviewRepository.Hit> hits =
                relatedRepository.findRelated(

                        type,

                        targetId,

                        viewerId,

                        mine,

                        songBlocksReady
                );


        // 중복 후기 ID 제거
        Set<Integer> reviewIds =
                hits.stream()
                        .map(
                                RelatedReviewRepository.Hit::reviewId
                        )
                        .collect(Collectors.toSet());


        // 후기 및 작성자 조회
        Map<Integer, Review> reviews =
                reviewRepository
                        .findAllByReviewIdIn(reviewIds)
                        .stream()
                        .collect(Collectors.toMap(

                                Review::getReviewId,

                                Function.identity()
                        ));


        // 좋아요 개수 조회
        Map<Integer, Long> likes = likesReady

                ? relatedRepository.getLikeCounts(reviewIds)

                : Map.of();


        // 댓글 개수 조회
        Map<Integer, Long> comments = commentsReady

                ? relatedRepository.getCommentCounts(reviewIds)

                : Map.of();


        // 공연 회차 정보
        List<ReviewTargetRepository.SessionInfo> sessions =
                type == ReviewType.CONCERT

                        ? targetRepository.getSessions(
                        (Integer) targetId
                )

                        : List.of();


        // 최종 응답 목록
        List<RelatedReviewResponse> result =
                new ArrayList<>();


        for (RelatedReviewRepository.Hit hit : hits) {

            Review review =
                    reviews.get(hit.reviewId());


            if (review == null) {
                continue;
            }


            // 후기 작성자 여부 확인
            boolean owner =
                    Objects.equals(

                            review.getMember().getId(),

                            viewerId
                    );


            // 공개 여부 및 작성자 재검증
            if (mine && !owner) {
                continue;
            }


            if (!mine
                    && (owner || !review.isPublicVisible())) {

                continue;
            }


            // 목록에 표시할 본문 일부 생성
            String content;


            // 공연 및 앨범에 포함된 곡별 감상
            if (hit.blockId() != null) {

                Map<?, ?> block = findBlock(

                        review.getBodyJson(),

                        hit.blockId()
                );


                content = block == null

                        ? shorten(hit.blockContent())

                        : preview(block);

            } else {

                // 일반 후기 및 독립적인 감상
                content = preview(
                        review.getBodyJson()
                );
            }


            // 관람 공연 회차 정보
            List<ReviewTargetRepository.SessionInfo> attended =
                    sessions.stream()
                            .filter(session ->

                                    review.getSessionIds()
                                            .contains(
                                                    session.sessionId()
                                            )
                            )
                            .toList();


            // 관람 날짜
            String sessionDate = attended.isEmpty()

                    ? null

                    : attended.stream()
                    .map(
                            ReviewTargetRepository
                                    .SessionInfo::concertDate
                    )
                    .collect(Collectors.joining(", "));


            // 단일 회차 관람 시 회차 번호 반환
            Integer sessionNumber =
                    attended.size() == 1

                            ? attended.get(0).sessionNumber()

                            : null;


            // 프론트에 반환할 데이터 생성
            result.add(

                    new RelatedReviewResponse(

                            review.getReviewId(),

                            review.getReviewType(),

                            hit.blockId(),

                            review.getTitle(),

                            content,

                            review.getMember()
                                    .getNickname(),

                            review.getMember()
                                    .getProfileImageUrl(),

                            review.isPublicVisible(),

                            owner,

                            review.getCreatedAt(),

                            sessionDate,

                            sessionNumber,

                            // 첨부 사진 정보
                            List.of(),

                            // 좋아요 개수
                            likesReady

                                    ? likes.getOrDefault(
                                    review.getReviewId(),
                                    0L
                            )

                                    : null,

                            // 댓글 개수
                            commentsReady

                                    ? comments.getOrDefault(
                                    review.getReviewId(),
                                    0L
                            )

                                    : null,

                            // 연계 앨범 정보
                            hit.albumId(),

                            hit.albumTitle(),

                            // 연계 공연 정보
                            hit.concertId(),

                            hit.concertTitle()
                    )
            );
        }


        // 작성일 기준 최신순 정렬
        result.sort(

                Comparator
                        .comparing(
                                RelatedReviewResponse::createdAt
                        )
                        .reversed()

                        .thenComparing(

                                RelatedReviewResponse::reviewId,

                                Comparator.reverseOrder()
                        )

                        .thenComparing(
                                r -> Objects.toString(
                                        r.blockId(),
                                        ""
                                )
                        )
        );


        // 일부 기능의 연동 대기 여부
        boolean partial =
                !songBlocksReady
                        || !likesReady
                        || !commentsReady
                        || type == ReviewType.CONCERT;


        return new RelatedReviewResponse.ListResponse(

                result,

                partial
        );
    }


    // 본문에서 특정 곡별 감상 블록 찾기
    private Map<?, ?> findBlock(

            Object value,

            String blockId

    ) {

        if (!(value instanceof Map<?, ?> node)) {

            return null;
        }


        // 현재 노드가 대상 곡별 감상 블록인지 확인
        if ("trackReview".equals(node.get("type"))

                && node.get("attrs")
                instanceof Map<?, ?> attrs

                && blockId.equals(attrs.get("blockId"))) {

            return node;
        }


        // 하위 노드 재귀 탐색
        if (node.get("content")
                instanceof List<?> children) {

            for (Object child : children) {

                Map<?, ?> result =
                        findBlock(
                                child,
                                blockId
                        );


                if (result != null) {

                    return result;
                }
            }
        }


        return null;
    }


    // Tiptap JSON에서 본문 미리보기 만들기
    private String preview(
            Object body
    ) {

        StringBuilder text =
                new StringBuilder();


        collectText(
                body,
                text
        );


        return shorten(
                text.toString()
        );
    }


    // JSON 내부의 텍스트 추출
    private void collectText(

            Object value,

            StringBuilder text

    ) {

        if (!(value instanceof Map<?, ?> node)) {

            return;
        }


        // 텍스트 노드의 실제 내용 추출
        if ("text".equals(node.get("type"))

                && node.get("text")
                instanceof String valueText) {

            text.append(valueText);

            text.append(" ");
        }


        // 하위 노드 재귀 탐색
        if (node.get("content")
                instanceof List<?> children) {

            for (Object child : children) {

                collectText(
                        child,
                        text
                );
            }
        }
    }


    // 본문 미리보기 길이 제한
    private String shorten(
            String text
    ) {

        if (text == null) {

            return "";
        }


        String result = text.trim();


        // 유니코드 문자 수 확인
        int length = result.codePointCount(

                0,

                result.length()
        );


        // 150자 이하인 경우 원본 유지
        if (length <= 150) {

            return result;
        }


        // 150자 초과 시 미리보기 생성
        return result.substring(

                0,

                result.offsetByCodePoints(0, 150)

        ) + "...";
    }


    // 개발 환경에 대상 테이블이 있는지 확인
    private void requireTable(
            String table
    ) {

        if (!relatedRepository.tableReady(table)) {

            throw new BusinessException(
                    ErrorCode.SERVICE_UNAVAILABLE
            );
        }
    }
}