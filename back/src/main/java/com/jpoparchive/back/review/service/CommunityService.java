package com.jpoparchive.back.review.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;

import com.jpoparchive.back.member.entity.Member;
import com.jpoparchive.back.member.entity.MemberStatus;
import com.jpoparchive.back.member.repository.MemberRepository;
import com.jpoparchive.back.member.security.MemberPrincipal;

import com.jpoparchive.back.review.dto.CommunityResponse;

import com.jpoparchive.back.review.entity.Comment;
import com.jpoparchive.back.review.entity.Review;
import com.jpoparchive.back.review.entity.ReviewLike;
import com.jpoparchive.back.review.entity.ReviewLikeId;

import com.jpoparchive.back.review.repository.CommentRepository;
import com.jpoparchive.back.review.repository.ReviewLikeRepository;
import com.jpoparchive.back.review.repository.ReviewRepository;
import com.jpoparchive.back.review.repository.RelatedReviewRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.context.ApplicationEventPublisher;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CommunityService {

    private final ReviewRepository reviewRepository;

    private final CommentRepository commentRepository;

    private final ReviewLikeRepository likeRepository;

    private final MemberRepository memberRepository;

    private final RelatedReviewRepository relatedRepository;

    private final ApplicationEventPublisher eventPublisher;


    // 1. 공개 기록 목록 조회
    public CommunityResponse.PublicRecords getPublicRecords(

            MemberPrincipal principal,

            int page,

            int size
    ) {

        if (page < 0 || size < 1 || size > 50) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }

        Long viewerId = principal == null
                ? -1L
                : principal.id();

        Slice<Review> reviews =
                reviewRepository.findPublicRecords(

                        viewerId,

                        PageRequest.of(page, size)
                );


        List<Integer> reviewIds =
                reviews.getContent()
                        .stream()
                        .map(Review::getReviewId)
                        .toList();


        Map<Integer, Long> likes =
                relatedRepository
                        .getLikeCounts(reviewIds);

        Map<Integer, Long> comments =
                relatedRepository
                        .getCommentCounts(reviewIds);


        List<CommunityResponse.PublicItem> items =
                reviews.getContent()
                        .stream()
                        .map(review ->

                                new CommunityResponse.PublicItem(

                                        review.getReviewId(),

                                        review.getReviewType(),

                                        review.getTitle(),

                                        preview(review.getBodyJson()),

                                        review.getMember()
                                                .getNickname(),

                                        review.getMember()
                                                .getProfileImageUrl(),

                                        review.isPublicVisible(),

                                        review.getCreatedAt(),

                                        likes.getOrDefault(
                                                review.getReviewId(), 0L
                                        ),

                                        comments.getOrDefault(
                                                review.getReviewId(), 0L
                                        )
                                )
                        )
                        .toList();


        return new CommunityResponse.PublicRecords(

                items,

                page,

                size,

                reviews.hasNext()
        );
    }


    // 2. 댓글 목록 조회
    public List<CommunityResponse.CommentItem> getComments(

            MemberPrincipal principal,

            Integer reviewId
    ) {

        Review review = findReview(reviewId);

        requireReadable(review, principal);

        return commentsOf(review, principal);
    }


    // 3. 댓글 등록
    @Transactional
    public CommunityResponse.CommentItem createComment(

            MemberPrincipal principal,

            Integer reviewId,

            CommunityResponse.CommentRequest request
    ) {

        Member member = requireMember(principal);

        Review review = findReviewForUpdate(reviewId);

        requireReadable(review, principal);

        // 공개된 게시글에만 신규 댓글 작성 가능
        requirePublic(review);

        String content =
                validateContent(request.content());


        // 새로운 댓글 생성
        Comment comment = new Comment(

                review,

                member,

                content
        );

        commentRepository.saveAndFlush(comment);


        // 다른 회원의 게시글에 댓글을 작성했을 경우
        // 알림 기능과 연계할 이벤트 발생
        if (!isReviewOwner(review, principal)) {

            eventPublisher.publishEvent(
                    new CommentCreated(

                            comment.getCommentId(),

                            review.getReviewId(),

                            review.getMember().getId(),

                            member.getId(),

                            member.getNickname()
                    )
            );
        }


        return CommunityResponse.CommentItem.from(

                comment,

                true,

                true
        );
    }


    // 4. 댓글 수정
    @Transactional
    public CommunityResponse.CommentItem updateComment(

            MemberPrincipal principal,

            Integer reviewId,

            Integer commentId,

            CommunityResponse.CommentRequest request
    ) {

        requireMember(principal);

        Review review = findReviewForUpdate(reviewId);

        requireReadable(review, principal);

        Comment comment = findComment(
                reviewId, commentId
        );


        // 댓글 작성자 본인만 수정 가능
        if (!Objects.equals(

                comment.getMember().getId(),

                principal.id()

        )) {

            throw new BusinessException(
                    ErrorCode.FORBIDDEN
            );
        }


        comment.updateContent(
                validateContent(request.content())
        );


        return CommunityResponse.CommentItem.from(

                comment,

                true,

                true
        );
    }


    // 5. 댓글 삭제
    @Transactional
    public void deleteComment(

            MemberPrincipal principal,

            Integer reviewId,

            Integer commentId
    ) {

        requireMember(principal);

        Review review = findReviewForUpdate(reviewId);

        requireReadable(review, principal);

        Comment comment = findComment(
                reviewId, commentId
        );


        boolean commentOwner = Objects.equals(

                comment.getMember().getId(),

                principal.id()
        );

        boolean reviewOwner =
                isReviewOwner(review, principal);


        // 댓글 작성자 또는 게시글 작성자만 삭제 가능
        if (!commentOwner && !reviewOwner) {

            throw new BusinessException(
                    ErrorCode.FORBIDDEN
            );
        }


        commentRepository.delete(comment);
    }


    // 6. 좋아요 상태 조회
    public CommunityResponse.LikeStatus getLikeStatus(

            MemberPrincipal principal,

            Integer reviewId
    ) {

        Review review = findReview(reviewId);

        requireReadable(review, principal);

        return likeStatus(review, principal);
    }


    // 7. 좋아요 등록
    @Transactional
    public CommunityResponse.LikeStatus addLike(

            MemberPrincipal principal,

            Integer reviewId
    ) {

        Member member = requireMember(principal);

        Review review = findReviewForUpdate(reviewId);

        requireReadable(review, principal);

        requirePublic(review);


        // 자신의 게시글에 좋아요 등록 금지
        if (isReviewOwner(review, principal)) {

            throw new BusinessException(
                    ErrorCode.FORBIDDEN
            );
        }


        ReviewLikeId id = new ReviewLikeId(

                reviewId,

                member.getId()
        );


        // 이미 좋아요를 눌렀다면 중복 저장하지 않음
        if (!likeRepository.existsById(id)) {

            ReviewLike like = new ReviewLike(

                    review,

                    member
            );

            likeRepository.saveAndFlush(like);
        }


        return likeStatus(review, principal);
    }


    // 8. 좋아요 취소
    @Transactional
    public CommunityResponse.LikeStatus removeLike(

            MemberPrincipal principal,

            Integer reviewId
    ) {

        Member member = requireMember(principal);

        Review review = findReviewForUpdate(reviewId);

        requireReadable(review, principal);

        requirePublic(review);

        if (isReviewOwner(review, principal)) {

            throw new BusinessException(
                    ErrorCode.FORBIDDEN
            );
        }


        ReviewLikeId id = new ReviewLikeId(

                reviewId,

                member.getId()
        );


        // 본인이 등록한 좋아요만 삭제
        if (likeRepository.existsById(id)) {

            likeRepository.deleteById(id);

            likeRepository.flush();
        }


        return likeStatus(review, principal);
    }


    // 9. 후기 상세 화면에 전달할 댓글·좋아요 정보
    public CommunityResponse.Engagement getEngagement(

            Review review,

            MemberPrincipal principal
    ) {

        requireReadable(review, principal);

        List<CommunityResponse.CommentItem> comments =
                commentsOf(review, principal);

        CommunityResponse.LikeStatus status =
                likeStatus(review, principal);

        return new CommunityResponse.Engagement(

                comments,

                comments.size(),

                status.likeCount(),

                status.isLiked()
        );
    }


    // 댓글 목록을 응답 DTO로 변환
    private List<CommunityResponse.CommentItem> commentsOf(

            Review review,

            MemberPrincipal principal
    ) {

        boolean reviewOwner =
                isReviewOwner(review, principal);


        return commentRepository

                .findAllByReview_ReviewIdOrderByCreatedAtAscCommentIdAsc(
                        review.getReviewId()
                )

                .stream()

                .map(comment -> {

                    boolean commentOwner =
                            principal != null

                                    && Objects.equals(

                                    comment.getMember().getId(),

                                    principal.id()
                            );

                    return CommunityResponse.CommentItem.from(

                            comment,

                            commentOwner,

                            commentOwner || reviewOwner
                    );
                })

                .toList();
    }


    // 좋아요 개수 및 자신의 등록 여부
    private CommunityResponse.LikeStatus likeStatus(

            Review review,

            MemberPrincipal principal
    ) {

        long count = likeRepository
                .countById_ReviewId(
                        review.getReviewId()
                );

        boolean isLiked = false;

        if (principal != null) {

            ReviewLikeId id = new ReviewLikeId(

                    review.getReviewId(),

                    principal.id()
            );

            isLiked = likeRepository.existsById(id);
        }


        return new CommunityResponse.LikeStatus(

                count,

                isLiked
        );
    }


    // 댓글 조회
    private Comment findComment(

            Integer reviewId,

            Integer commentId
    ) {

        return commentRepository

                .findByCommentIdAndReview_ReviewId(

                        commentId,

                        reviewId
                )

                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.NOT_FOUND
                        )
                );
    }


    // 게시글 조회
    private Review findReview(Integer reviewId) {

        return reviewRepository

                .findById(reviewId)

                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.NOT_FOUND
                        )
                );
    }


    // 수정 작업용 게시글 조회 및 잠금
    private Review findReviewForUpdate(
            Integer reviewId
    ) {

        return reviewRepository

                .findOneByReviewId(reviewId)

                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.NOT_FOUND
                        )
                );
    }


    // 게시글 작성자 확인
    private boolean isReviewOwner(

            Review review,

            MemberPrincipal principal
    ) {

        return principal != null

                && Objects.equals(

                review.getMember().getId(),

                principal.id()
        );
    }


    // 비공개 게시글의 외부 접근 차단
    private void requireReadable(

            Review review,

            MemberPrincipal principal
    ) {

        if (!review.isPublicVisible()

                && !isReviewOwner(
                review,
                principal
        )) {

            throw new BusinessException(
                    ErrorCode.NOT_FOUND
            );
        }
    }


    // 공개 게시글 확인
    private void requirePublic(Review review) {

        if (!review.isPublicVisible()) {

            throw new BusinessException(
                    ErrorCode.FORBIDDEN
            );
        }
    }


    // 댓글 내용 검증
    private String validateContent(
            String content
    ) {

        if (content == null

                || content.isBlank()

                || content.length() > 500) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }

        return content.trim();
    }


    // 로그인 및 회원 상태 확인
    private Member requireMember(
            MemberPrincipal principal
    ) {

        if (principal == null) {

            throw new BusinessException(
                    ErrorCode.UNAUTHORIZED
            );
        }


        Member member = memberRepository

                .findOneById(principal.id())

                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.UNAUTHORIZED
                        )
                );


        if (member.getStatus()
                == MemberStatus.SUSPENDED) {

            throw new BusinessException(
                    ErrorCode.ACCOUNT_SUSPENDED
            );
        }


        if (!member.isEmailVerified()) {

            throw new BusinessException(
                    ErrorCode.EMAIL_NOT_VERIFIED
            );
        }

        return member;
    }


    // 공개 목록의 본문 미리보기
    private String preview(Object body) {

        StringBuilder text = new StringBuilder();

        collectText(body, text);

        String result = text.toString().trim();

        int length = result.codePointCount(
                0, result.length()
        );

        return length <= 150

                ? result

                : result.substring(

                0,

                result.offsetByCodePoints(0, 150)

        ) + "...";
    }


    // Tiptap JSON에서 텍스트만 추출
    private void collectText(

            Object value,

            StringBuilder result
    ) {

        if (!(value instanceof Map<?, ?> node)) {
            return;
        }

        if ("text".equals(node.get("type"))

                && node.get("text")
                instanceof String text) {

            result.append(text).append(" ");
        }

        if (node.get("content")
                instanceof List<?> children) {

            for (Object child : children) {

                collectText(child, result);
            }
        }
    }


    // 다음 작업인 알림 API에서 사용할 이벤트
    public record CommentCreated(

            Integer commentId,

            Integer reviewId,

            Long receiverId,

            Long writerId,

            String writerNickname

    ) {}
}