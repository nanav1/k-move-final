
import api from "./client";


// ========================================
// SCR-001 공연 캘린더 일정 조회
// ========================================

export async function getCalendarEvents(
    startDate,
    endDate,
    favoriteOnly = false
) {

    const response = await api.get("/concerts", {
        params: {
            startDate,
            endDate,
            favoriteOnly
        }
    });

    return response.data;
}


// ========================================
// SCR-001 메인 화면 요약 조회
// ========================================

export async function getHomeSummary() {

    const response = await api.get("/home/summary");

    return response.data;
}


// ========================================
// SCR-007 공연 상세 조회
// ========================================

export async function getConcertDetail(concertId) {

    const response = await api.get(
        `/concerts/${concertId}`
    );

    return response.data;
}


// ========================================
// SCR-007 외부 공연 상세 조회
// ========================================

export async function getExternalConcertDetail(setlistId) {

    const response = await api.get(
        `/concerts/external/${setlistId}`
    );

    return response.data;
}


// ========================================
// SCR-007 공연 회차별 세트리스트 조회
// ========================================

export async function getSessionSetlist(
    concertId,
    sessionId,
    config = {}
) {

    const response = await api.get(
        `/concerts/${concertId}/sessions/${sessionId}/setlist`,
        config
    );

    return response.data;
}


// ========================================
// SCR-007 공연 후기 목록 조회
// 관리자 공개 후기 조회에서도 재사용
// ========================================

export async function getConcertReviews(
    concertId,
    scope = "others",
    config = {}
) {

    const response = await api.get(
        `/concerts/${concertId}/reviews`,
        {
            ...config,

            params: { scope }
        }
    );

    return response.data;
}


// ========================================
// SCR-003 / SCR-024 아티스트별 공연 목록 조회
// ========================================


export async function getArtistConcerts(
    artistId,
    period = "upcoming",
    limit = 3,
    page = 1,
    countryCode = null
) {

    const response = await api.get(
        `/artists/${artistId}/concerts`,
        {
            params: {
                period,
                limit,
                page,
                countryCode
            }
        }
    );

    return response.data;
}


// 외부 공연 DB 등록
export async function importExternalConcert(setlistId) {

    const response = await api.post(

        `/concerts/external/${encodeURIComponent(setlistId)}/import`

    );

    return response.data;
}

// 세트리스트 개별 곡 MBID 조회
export async function resolveSetlistSong(
    title,
    artistId,
    artistName
) {

    const response = await api.get(
        "/concerts/songs/resolve",
        {
            params: {
                title,
                artistId,
                artistName
            }
        }
    );

    return response.data;
}