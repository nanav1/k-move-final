package com.jpoparchive.back.review.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;

import com.jpoparchive.back.member.entity.Member;
import com.jpoparchive.back.member.entity.MemberStatus;
import com.jpoparchive.back.member.repository.MemberRepository;
import com.jpoparchive.back.member.security.MemberPrincipal;

import com.jpoparchive.back.review.dto.ReviewRequest;
import com.jpoparchive.back.review.dto.ReviewResponse;

import com.jpoparchive.back.review.entity.Review;
import com.jpoparchive.back.review.entity.ReviewType;

import com.jpoparchive.back.review.repository.ReviewRepository;
import com.jpoparchive.back.review.repository.ReviewTargetRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jpoparchive.back.music.service.AlbumService;
import com.jpoparchive.back.music.service.SongService;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashSet;
import java.util.Objects;

import com.jpoparchive.back.review.dto.CommunityResponse;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final MemberRepository memberRepository;
    private final ReviewTargetRepository targetRepository;
    private final CommunityService communityService;

    private final ReviewPhotoService reviewPhotoService;

    private final AlbumService albumService;
    private final SongService songService;
    private final TransactionTemplate transactionTemplate;


    // 1. 후기 등록
    public ReviewResponse create(
            MemberPrincipal principal,
            ReviewRequest request
    ) {

        // 로그인 회원 확인
        requireMember(principal, false);

        // 본문 검증
        validateBody(request.bodyJson());

        // 트랜잭션 외부에서 음악 데이터 확보
        ensureMusicTarget(request);

        return transactionTemplate.execute(status -> {

            // 회원 잠금 및 상태 재검증
            Member member = requireMember(principal);

            reviewPhotoService.lockOwner(member.getId());

            // 기록 대상 및 공연 회차 검증
            Set<Integer> sessions = validateTarget(
                    request,
                    request.releaseId()
            );

            // 새로운 후기 생성
            Review review = new Review(
                    member,
                    request.reviewType(),
                    request.albumId(),
                    request.releaseId(),
                    request.songId(),
                    request.title().trim(),
                    request.bodyJson(),
                    Boolean.TRUE.equals(request.isPublic()),
                    sessions
            );

            // DB 저장
            reviewRepository.save(review);

            // 이미지 정보 동기화
            reviewPhotoService.sync(review);

            // 저장된 후기 반환
            return toResponse(review, principal);
        });
    }


    // 2. 후기 상세 조회
    @Transactional(readOnly = true)
    public ReviewResponse getDetail(
            MemberPrincipal principal,
            Integer reviewId
    ) {

        Review review = reviewRepository
                .findById(reviewId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.NOT_FOUND));

        // 비공개 기록은 작성자 본인만 조회 가능
        if (!review.isPublicVisible()
                && !isOwner(review, principal)) {

            throw new BusinessException(
                    ErrorCode.NOT_FOUND);
        }

        return toResponse(review, principal);
    }


    // 3. 후기 수정
    @Transactional
    public ReviewResponse update(
            MemberPrincipal principal,
            Integer reviewId,
            ReviewRequest request
    ) {

        requireMember(principal);

        reviewPhotoService.lockOwner(principal.id());

        Review review = findForUpdate(reviewId);

        // 작성자 본인 확인
        requireOwner(review, principal);

        // 기존 기록 유형 및 대상 변경 방지
        if (review.getReviewType() != request.reviewType()
                || !Objects.equals(
                review.getAlbumId(), request.albumId())
                || !Objects.equals(
                review.getSongId(), request.songId())) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST);
        }

        // 다른 공연으로 변경할 수 없음
        if (review.getReviewType() == ReviewType.CONCERT) {

            Integer oldConcertId =
                    targetRepository.getConcertIdBySession(
                            review.getSessionIds()
                                    .iterator().next());

            if (!Objects.equals(
                    oldConcertId,
                    request.concertId())) {

                throw new BusinessException(
                        ErrorCode.BAD_REQUEST);
            }
        }

        // 이미지·곡별 감상 연동 전에는
        // 해당 데이터가 있는 기존 기록 수정 제한
        if (hasDeferredNode(review.getBodyJson(), false)) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST);
        }

        // 새 본문 검증
        validateBody(request.bodyJson());

        String releaseId = request.releaseId() != null
                ? request.releaseId()
                : review.getReleaseId();

        Set<Integer> sessions =
                validateTarget(request, releaseId);

        boolean publicVisible =
                request.isPublic() == null
                        ? review.isPublicVisible()
                        : request.isPublic();

        // 후기 정보 변경
        review.update(
                request.title().trim(),
                request.bodyJson(),
                publicVisible,
                releaseId,
                sessions
        );

        // DB 저장
        reviewRepository.save(review);

        // 이미지정보 동기화
        reviewPhotoService.sync(review);

        return toResponse(review, principal);
    }


    // 4. 후기 삭제
    @Transactional
    public void delete(
            MemberPrincipal principal,
            Integer reviewId
    ) {

        requireMember(principal);

        reviewPhotoService.lockOwner(principal.id());

        Review review = findForUpdate(reviewId);

        // 작성자 본인 확인
        requireOwner(review, principal);

        // 아직 연동되지 않은 곡별 감상 삭제 제한
        if (hasDeferredNode(review.getBodyJson(), false)) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST);
        }

        // 첨부 이미지 삭제 예약
        reviewPhotoService.deleteAll(review);

        // 후기 삭제
        reviewRepository.delete(review);
    }

    // 후기 작성 대상 음악 데이터 확보
    private void ensureMusicTarget(ReviewRequest request) {

        if (request.reviewType() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST);
        }

        boolean hasSessions = request.sessionIds() != null
                && !request.sessionIds().isEmpty();

        switch (request.reviewType()) {

            case CONCERT -> {
                // 공연 정보는 기존 DB 조회 방식 유지
            }

            case ALBUM -> {

                if (request.albumId() == null
                        || request.albumId().isBlank()
                        || request.songId() != null
                        || request.concertId() != null
                        || hasSessions) {

                    throw new BusinessException(ErrorCode.BAD_REQUEST);
                }

                albumService.ensureAlbum(
                        request.albumId(),
                        request.releaseId()
                );
            }

            case SONG -> {

                if (request.songId() == null
                        || request.songId().isBlank()
                        || request.albumId() != null
                        || request.concertId() != null
                        || request.releaseId() != null
                        || hasSessions) {

                    throw new BusinessException(ErrorCode.BAD_REQUEST);
                }

                songService.ensureSong(request.songId());
            }
        }
    }

    // 기록 유형별 대상 검증
    private Set<Integer> validateTarget(
            ReviewRequest request,
            String releaseId
    ) {

        Set<Integer> sessions = new LinkedHashSet<>();

        if (request.sessionIds() != null) {
            sessions.addAll(request.sessionIds());
        }

        if (request.reviewType() == null) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST);
        }

        switch (request.reviewType()) {

            case CONCERT -> {

                // 공연 후기는 공연 ID와 관람 회차 필수
                if (request.concertId() == null
                        || sessions.isEmpty()
                        || request.albumId() != null
                        || request.songId() != null
                        || releaseId != null) {

                    throw new BusinessException(
                            ErrorCode.BAD_REQUEST);
                }

                // 실제 공연 존재 여부 확인
                targetRepository.getConcert(
                        request.concertId());

                List<ReviewTargetRepository.SessionInfo>
                        availableSessions =
                        targetRepository.getSessions(
                                request.concertId());

                // 동일 공연에 속한 종료 회차만 허용
                for (Integer sessionId : sessions) {

                    boolean valid = availableSessions
                            .stream()
                            .anyMatch(session ->
                                    session.sessionId()
                                            .equals(sessionId)
                                            && "ENDED".equals(
                                            session.status()));

                    if (!valid) {
                        throw new BusinessException(
                                ErrorCode.BAD_REQUEST);
                    }
                }
            }

            case ALBUM -> {

                if (request.albumId() == null
                        || request.albumId().isBlank()
                        || request.songId() != null
                        || request.concertId() != null
                        || !sessions.isEmpty()) {

                    throw new BusinessException(
                            ErrorCode.BAD_REQUEST);
                }

                targetRepository.getAlbum(
                        request.albumId());

                if (releaseId != null) {

                    targetRepository.validateRelease(
                            request.albumId(),
                            releaseId
                    );
                }
            }

            case SONG -> {

                if (request.songId() == null
                        || request.songId().isBlank()
                        || request.albumId() != null
                        || request.concertId() != null
                        || releaseId != null
                        || !sessions.isEmpty()) {

                    throw new BusinessException(
                            ErrorCode.BAD_REQUEST);
                }

                targetRepository.getSong(
                        request.songId());
            }
        }

        return sessions;
    }


    // 후기 응답 데이터 구성
    private ReviewResponse toResponse(
            Review review,
            MemberPrincipal principal
    ) {

        ReviewTargetRepository.ConcertInfo concert = null;
        ReviewTargetRepository.AlbumInfo album = null;
        ReviewTargetRepository.SongInfo song = null;

        List<ReviewTargetRepository.SessionInfo>
                sessions = List.of();

        List<ReviewTargetRepository.SessionInfo>
                allSessions = List.of();

        switch (review.getReviewType()) {

            case CONCERT -> {

                Integer firstSessionId =
                        review.getSessionIds()
                                .iterator().next();

                Integer concertId =
                        targetRepository
                                .getConcertIdBySession(
                                        firstSessionId);

                concert = targetRepository
                        .getConcert(concertId);

                allSessions = targetRepository
                        .getSessions(concertId);

                sessions = allSessions.stream()
                        .filter(session ->
                                review.getSessionIds()
                                        .contains(
                                                session.sessionId()))
                        .toList();
            }

            case ALBUM -> album =
                    targetRepository.getAlbum(
                            review.getAlbumId());

            case SONG -> song =
                    targetRepository.getSong(
                            review.getSongId());
        }

        // 댓글 및 좋아요 정보 조회
        CommunityResponse.Engagement engagement =
                communityService.getEngagement(

                        review,

                        principal
                );

        return new ReviewResponse(

                ReviewResponse.ReviewInfo.from(

                        review,

                        isOwner(review, principal),

                        engagement
                ),

                concert,

                album,

                song,

                sessions,

                allSessions,

                engagement.comments()
        );
    }


    // Tiptap 본문 검증
    private void validateBody(
            Map<String, Object> body
    ) {

        if (body == null
                || !"doc".equals(body.get("type"))
                || !(body.get("content") instanceof List<?>)
                || !validateNode(body, 0)) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST);
        }
    }


    // 본문 내부의 텍스트 또는 이미지 확인
    private boolean validateNode(
            Object value,
            int depth
    ) {

        if (depth > 64
                || !(value instanceof Map<?, ?> node)
                || !(node.get("type") instanceof String type)
                || type.isBlank()) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST);
        }

        // 팀원 기능 연동 이후 허용할 노드
        if ("trackReview".equals(type)) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST);
        }

        boolean hasContent =
                ("text".equals(type)
                        && node.get("text") instanceof String text
                        && !text.isBlank())
                        || "image".equals(type);

        Object content = node.get("content");

        if (content != null) {

            if (!(content instanceof List<?> children)) {
                throw new BusinessException(
                        ErrorCode.BAD_REQUEST);
            }

            for (Object child : children) {

                boolean childHasContent =
                        validateNode(child, depth + 1);

                hasContent = hasContent || childHasContent;
            }
        }

        return hasContent;
    }


    // 아직 연동되지 않은 첨부·곡별 감상 존재 여부
    private boolean hasDeferredNode(
            Object value,
            boolean includeImages
    ) {

        if (!(value instanceof Map<?, ?> node)) {
            return false;
        }

        if ("trackReview".equals(node.get("type"))
                || (includeImages
                && "image".equals(node.get("type")))) {

            return true;
        }

        if (node.get("content")
                instanceof List<?> children) {

            for (Object child : children) {

                if (hasDeferredNode(child, includeImages)) {
                    return true;
                }
            }
        }

        return false;
    }


    // 수정·삭제용 후기 조회
    private Review findForUpdate(Integer reviewId) {

        return reviewRepository
                .findOneByReviewId(reviewId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.NOT_FOUND));
    }


    // 작성자 본인인지 확인
    private boolean isOwner(
            Review review,
            MemberPrincipal principal
    ) {

        return principal != null
                && Objects.equals(
                review.getMember().getId(),
                principal.id()
        );
    }


    // 작성자 권한 검사
    private void requireOwner(
            Review review,
            MemberPrincipal principal
    ) {

        if (!isOwner(review, principal)) {

            throw new BusinessException(
                    ErrorCode.FORBIDDEN);
        }
    }


    // 로그인 및 회원 상태 확인
    private Member requireMember(MemberPrincipal principal) {
        return requireMember(principal, true);
    }

    // 회원 잠금 여부에 따른 로그인 및 회원 상태 확인
    private Member requireMember(
            MemberPrincipal principal,
            boolean lock
    ) {

        if (principal == null) {
            throw new BusinessException(
                    ErrorCode.UNAUTHORIZED);
        }

        Member member = (lock
                ? memberRepository.findOneById(principal.id())
                : memberRepository.findById(principal.id()))
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.UNAUTHORIZED));

        if (member.getStatus() == MemberStatus.SUSPENDED) {

            throw new BusinessException(
                    ErrorCode.ACCOUNT_SUSPENDED);
        }

        if (!member.isEmailVerified()) {

            throw new BusinessException(
                    ErrorCode.EMAIL_NOT_VERIFIED);
        }

        return member;
    }
}