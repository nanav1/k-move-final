import api from "./client";

// ========================================
// SCR-004 앨범 감상 조회
// ========================================

export async function getAlbumReviews(albumId, scope) {

    const response = await api.get(
        `/albums/${albumId}/reviews`,
        {
            params: { scope }
        }
    );

    return response.data;
}


// ========================================
// SCR-005 곡 감상 조회
// ========================================

export async function getSongReviews(songId, scope) {

    const response = await api.get(
        `/songs/${songId}/reviews`,
        {
            params: { scope }
        }
    );

    return response.data;
}

// SCR-010 기록 상세 조회
export async function getReviewDetail(reviewId) {

    const response = await api.get(
        `/reviews/${reviewId}`
    );

    return response.data;
}

// 후기 등록
export async function createReview(data) {

    const response = await api.post(
        "/reviews",
        data
    );

    return response.data;
}


// 후기 수정
export async function updateReview(reviewId, data) {

    const response = await api.patch(
        `/reviews/${reviewId}`,
        data
    );

    return response.data;
}


// 후기 삭제
export async function deleteReview(reviewId) {

    const response = await api.delete(
        `/reviews/${reviewId}`
    );

    return response.data;
}



// 댓글 목록 조회
export async function getReviewComments(reviewId) {

    const response = await api.get(
        `/reviews/${reviewId}/comments`
    );

    return response.data;
}


// 댓글 등록
export async function createReviewComment(reviewId, content) {

    const response = await api.post(
        `/reviews/${reviewId}/comments`,
        { content }
    );

    return response.data;
}


// 댓글 수정
export async function updateReviewComment(reviewId, commentId, content) {

    const response = await api.patch(
        `/reviews/${reviewId}/comments/${commentId}`,
        { content }
    );

    return response.data;
}


// 댓글 삭제
export async function deleteReviewComment(reviewId, commentId) {

    const response = await api.delete(
        `/reviews/${reviewId}/comments/${commentId}`
    );

    return response.data;
}

// 좋아요 상태 조회
export async function getReviewLikeStatus(reviewId) {

    const response = await api.get(
        `/reviews/${reviewId}/likes`
    );

    return response.data;
}


// 좋아요 등록
export async function addReviewLike(reviewId) {

    const response = await api.post(
        `/reviews/${reviewId}/likes`
    );

    return response.data;
}


// 좋아요 취소
export async function removeReviewLike(reviewId) {

    const response = await api.delete(
        `/reviews/${reviewId}/likes`
    );

    return response.data;
}