import {
    getReviewDetail,
    deleteReview,
    getReviewComments,
    createReviewComment,
    updateReviewComment,
    deleteReviewComment,
    getReviewLikeStatus,
    addReviewLike,
    removeReviewLike,
} from "../../api/reviewApi";

// 기록 유형
export const REVIEW_TYPES = {
    CONCERT: "CONCERT",
    ALBUM: "ALBUM",
    SONG: "SONG",
};


// 기록 유형별 표시 명칭
export function getReviewTypeLabel(type) {

    switch (type) {
        case REVIEW_TYPES.CONCERT:
            return "공연 후기";

        case REVIEW_TYPES.ALBUM:
            return "앨범 감상";

        case REVIEW_TYPES.SONG:
            return "곡 감상";

        default:
            return "감상 기록";
    }
}


// Tiptap 본문 데이터 변환
export function parseReviewContent(content) {

    if (!content) {
        return {
            type: "doc",
            content: [
                {
                    type: "paragraph",
                },
            ],
        };
    }

    const parsed = typeof content === "string"
        ? JSON.parse(content)
        : content;

    if (
        parsed?.type !== "doc" ||
        !Array.isArray(parsed.content)
    ) {
        throw new Error(
            "본문 데이터 형식이 올바르지 않습니다."
        );
    }

    return parsed;
}


// 기록 상세 정보 조회
export async function getReviewDetailData(reviewId) {

    if (!reviewId) {
        throw new Error(
            "기록 정보가 지정되지 않았습니다."
        );
    }

    const response = await getReviewDetail(reviewId);

    if (!response.success || !response.data?.review) {
        throw new Error(
            response.message ||
            "기록 정보를 조회하지 못했습니다."
        );
    }

    const data = response.data;

    const review = {
        ...data.review,
        content: parseReviewContent(
            data.review.content
        ),
    };

    // 기록 유형 검증
    if (!Object.values(REVIEW_TYPES).includes(review.type)) {
        throw new Error(
            "올바르지 않은 기록 유형입니다."
        );
    }

    return {
        review,

        concert: data.concert ?? null,
        album: data.album ?? null,
        song: data.song ?? null,

        // 관람 회차
        sessions: (data.allSessions ?? data.sessions ?? []).map(
            (session) => ({
                ...session,
                attended: (data.sessions ?? []).some(
                    (attendedSession) =>
                        String(attendedSession.sessionId) ===
                        String(session.sessionId)
                ),
            })
        ),

        comments: data.comments ?? [],
    };
}


// 기록 수정 화면 경로 생성
export function getReviewEditPath(review) {

    if (!review?.reviewId) return null;

    switch (review.type) {

        case REVIEW_TYPES.CONCERT:
            return `/reviews/concert/${review.reviewId}/edit`;

        case REVIEW_TYPES.ALBUM:
        case REVIEW_TYPES.SONG:
            return `/reviews/music/${review.reviewId}/edit`;

        default:
            return null;
    }
}


// 기록 수정 데이터 조회
export async function getReviewEditData(reviewId, allowedTypes) {

    const data = await getReviewDetailData(reviewId);

    if (data.review.isMine !== true) {
        throw new Error(
            "수정할 권한이 없습니다."
        );
    }

    if (!allowedTypes.includes(data.review.type)) {
        throw new Error(
            "올바르지 않은 기록 유형입니다."
        );
    }

    return data;
}

// 기록 삭제
export async function removeReview(reviewId) {

    if (!reviewId) {
        throw new Error(
            "기록 정보가 지정되지 않았습니다."
        );
    }

    const response = await deleteReview(reviewId);

    if (!response.success) {
        throw new Error(
            response.message ||
            "기록을 삭제하지 못했습니다."
        );
    }
}

// 댓글 입력값 검증
export function validateComment(content) {

    const trimmedContent = content.trim();

    if (!trimmedContent) {
        throw new Error("댓글 내용을 입력해주세요.");
    }

    if (trimmedContent.length > 500) {
        throw new Error("댓글은 500자 이하로 작성해주세요.");
    }

    return trimmedContent;
}

// 댓글 목록 조회
export async function getComments(reviewId) {

    const response = await getReviewComments(reviewId);

    if (!response.success) {
        throw new Error(
            response.message ||
            "댓글을 조회하지 못했습니다."
        );
    }

    return response.data ?? [];
}


// 댓글 등록
export async function submitComment(reviewId, content) {

    const validatedContent = validateComment(content);

    const response = await createReviewComment(
        reviewId,
        validatedContent
    );

    if (!response.success) {
        throw new Error(
            response.message ||
            "댓글을 등록하지 못했습니다."
        );
    }

    return response.data;
}


// 댓글 수정
export async function editComment(reviewId, commentId, content) {

    const validatedContent = validateComment(content);

    const response = await updateReviewComment(
        reviewId,
        commentId,
        validatedContent
    );

    if (!response.success) {
        throw new Error(
            response.message ||
            "댓글을 수정하지 못했습니다."
        );
    }

    return response.data;
}


// 댓글 삭제
export async function removeComment(reviewId, commentId) {

    const response = await deleteReviewComment(
        reviewId,
        commentId
    );

    if (!response.success) {
        throw new Error(
            response.message ||
            "댓글을 삭제하지 못했습니다."
        );
    }
}

// 좋아요 상태 조회
export async function getLikeStatus(reviewId) {

    const response = await getReviewLikeStatus(reviewId);

    if (!response.success) {
        throw new Error(
            response.message ||
            "좋아요 정보를 조회하지 못했습니다."
        );
    }

    return response.data;
}


// 좋아요 등록 및 취소
export async function toggleReviewLike(reviewId, isLiked) {

    const response = isLiked
        ? await removeReviewLike(reviewId)
        : await addReviewLike(reviewId);

    if (!response.success) {
        throw new Error(
            response.message ||
            "좋아요 처리에 실패했습니다."
        );
    }

    return response.data;
}