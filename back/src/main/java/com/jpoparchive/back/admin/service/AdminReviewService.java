package com.jpoparchive.back.admin.service;

import com.jpoparchive.back.admin.entity.AdminAction;
import com.jpoparchive.back.admin.repository.AdminActionRepository;
import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.member.repository.MemberRepository;
import com.jpoparchive.back.member.security.MemberPrincipal;
import com.jpoparchive.back.review.entity.Comment;
import com.jpoparchive.back.review.entity.Review;
import com.jpoparchive.back.review.entity.ReviewType;
import com.jpoparchive.back.review.repository.CommentRepository;
import com.jpoparchive.back.review.repository.ReviewRepository;
import com.jpoparchive.back.review.service.ReviewPhotoService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminReviewService {

    private final ReviewRepository reviews;
    private final CommentRepository comments;
    private final ReviewPhotoService photoService;
    private final MemberRepository members;
    private final AdminActionService actionService;
    private final AdminActionRepository actions;

    @Transactional(readOnly = true)
    public Result<ReviewItem> getReviews(
            MemberPrincipal principal, String keyword, int page, int limit
    ) {
        actionService.requireAdminAccess(principal);

        String query = keyword.strip();
        if (query.length() > 255) {
            throw new BusinessException(ErrorCode.BAD_REQUEST);
        }

        var pageable = pageOf(page, limit, Sort.by(
                Sort.Order.desc("createdAt"), Sort.Order.desc("reviewId")
        ));
        var slice = reviews.findByPublicVisibleTrueAndTitleContainingIgnoreCase(query, pageable);

        return new Result<>(
                slice.getContent().stream().map(ReviewItem::from).toList(),
                slice.hasNext()
        );
    }

    @Transactional(readOnly = true)
    public Result<CommentItem> getComments(
            MemberPrincipal principal, Integer reviewId, int page, int limit
    ) {
        actionService.requireAdminAccess(principal);

        if (!reviews.existsByReviewIdAndPublicVisibleTrue(reviewId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }

        var pageable = pageOf(page, limit, Sort.by("createdAt", "commentId"));
        var slice = comments.findByReview_ReviewIdAndReview_PublicVisibleTrue(reviewId, pageable);

        return new Result<>(
                slice.getContent().stream().map(CommentItem::from).toList(),
                slice.hasNext()
        );
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deleteReview(MemberPrincipal principal, Integer reviewId) {
        actionService.requireAdminAccess(principal);

        // 작성자의 사진 잠금을 먼저 잡고, 삭제 직전에 공개 상태를 다시 확인한다.
        Long ownerId = reviews.findPublicReviewOwnerId(reviewId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));

        photoService.lockOwner(ownerId);
        Review review = findPublicReviewForUpdate(reviewId);

        // DB 커밋 후에만 이미지를 정리한다. 연관 DB 행은 기존 FK로 삭제된다.
        photoService.deleteAll(review);
        reviews.delete(review);

        recordAction(principal, "REVIEW_DELETE", "REVIEW", reviewId, "공개 게시글 삭제");
    }

    @Transactional
    public void deleteComment(MemberPrincipal principal, Integer reviewId, Integer commentId) {
        actionService.requireAdminAccess(principal);
        findPublicReviewForUpdate(reviewId);

        Comment comment = comments.findByCommentIdAndReview_ReviewId(commentId, reviewId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));

        comments.delete(comment);
        recordAction(principal, "COMMENT_DELETE", "COMMENT", commentId,
                "공개 게시글 #" + reviewId + "의 댓글 삭제");
    }

    private Review findPublicReviewForUpdate(Integer reviewId) {
        return reviews.findByReviewIdAndPublicVisibleTrue(reviewId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    private void recordAction(
            MemberPrincipal principal, String type, String target, Integer id, String summary
    ) {
        actions.save(new AdminAction(
                members.getReferenceById(principal.id()), type, target, id.toString(), summary
        ));
    }

    private static PageRequest pageOf(int page, int limit, Sort sort) {
        if (page < 1 || limit < 1 || limit > 100) {
            throw new BusinessException(ErrorCode.BAD_REQUEST);
        }

        return PageRequest.of(page - 1, limit, sort);
    }

    public record Result<T>(List<T> items, boolean hasMore) {}

    public record ReviewItem(
            Integer reviewId, String title, ReviewType reviewType,
            String author, LocalDateTime createdAt
    ) {
        private static ReviewItem from(Review review) {
            return new ReviewItem(
                    review.getReviewId(), review.getTitle(), review.getReviewType(),
                    review.getMember().getNickname(), review.getCreatedAt()
            );
        }
    }

    public record CommentItem(
            Integer commentId, String content, String author, LocalDateTime createdAt
    ) {
        private static CommentItem from(Comment comment) {
            return new CommentItem(
                    comment.getCommentId(), comment.getContent(),
                    comment.getMember().getNickname(), comment.getCreatedAt()
            );
        }
    }
}