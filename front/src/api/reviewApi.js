import api from "./client";


// SCR-004 앨범 감상 조회


export async function getAlbumReviews(albumId, scope) {

    const response = await api.get(
        `/albums/${albumId}/reviews`,
        {
            params: { scope }
        }
    );

    return response.data;
}



// SCR-005 곡 감상 조회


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