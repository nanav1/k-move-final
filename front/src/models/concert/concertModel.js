import {
    getArtistConcerts as fetchArtistConcerts
} from "../../api/concertApi";
// ========================================
// SCR-007 공연 상세 화면 테스트 데이터
// ========================================

const previewConcert = {
    concertId: "preview",
    title: "IVE WORLD TOUR 〈SHOW WHAT I AM〉 ENCORE",
    artistId: null,
    artistName: "아티스트명 예시",
    concertDate: "2026-12-12T18:00:00",
    venue: "공연장 예시",
    imageUrl: null,
    status: "ENDED",
    price: "110,000원 ~ 165,000원"
};


// 예매 정보
const previewTickets = [
    {
        ticketId: 1,
        concertId: "preview",
        type: "선예매",
        startDate: "2026-11-01T18:00:00",
        endDate: "2026-11-02T18:00:00",
        platform: "예매처 예시",
        bookingUrl: null,
        status: "ENDED"
    },
    {
        ticketId: 2,
        concertId: "preview",
        type: "일반예매",
        startDate: "2026-11-03T20:00:00",
        endDate: "2026-12-11T18:00:00",
        platform: "예매처 예시",
        bookingUrl: null,
        status: "ENDED"
    }
];


// 공연 회차 정보
const previewSessions = [
    {
        sessionId: 1,
        concertId: "preview",
        sessionNumber: 1,
        concertDate: "2026-12-12T18:00:00",
        confirmed: true,
        status: "ENDED"
    },
    {
        sessionId: 2,
        concertId: "preview",
        sessionNumber: 2,
        concertDate: "2026-12-13T18:00:00",
        confirmed: true,
        status: "ENDED"
    }
];


// 회차별 세트리스트
const previewSetlist = [
    {
        sessionId: 1,
        order: 1,
        songId: null,
        title: "곡명 예시 1"
    },
    {
        sessionId: 1,
        order: 2,
        songId: null,
        title: "곡명 예시 2"
    },
    {
        sessionId: 1,
        order: 3,
        songId: null,
        title: "곡명 예시 3"
    },
    {
        sessionId: 2,
        order: 1,
        songId: null,
        title: "곡명 예시 4"
    }
];


// ========================================
// 공연 상세 조회
// ========================================

export async function getConcertDetail(concertId) {

    // 개발 환경의 화면 확인용 데이터
    if (import.meta.env.DEV && concertId === "preview") {

        return {
            preview: true,
            pending: false,
            concert: previewConcert,
            tickets: previewTickets,
            sessions: previewSessions,
            setlist: previewSetlist,
            reviews: []
        };
    }

    // 실제 공연 API 연동 대기
    return {
        preview: false,
        pending: true,
        concert: null,
        tickets: [],
        sessions: [],
        setlist: [],
        reviews: []
    };
}


// ========================================
// 회차별 세트리스트 조회
// ========================================

export function getSessionSetlist(setlist, sessionId) {

    const results = [];

    for (let i = 0; i < setlist.length; i++) {

        if (setlist[i].sessionId === sessionId) {
            results.push(setlist[i]);
        }
    }

    // 연주 순서 오름차순 정렬
    results.sort((a, b) => a.order - b.order);

    return results;
}


// ========================================
// 후기 작성 가능 회차 확인
// ========================================

export function canWriteReview(session) {

    return session?.confirmed === true &&
        session?.status === "ENDED";
}


// ========================================
// SCR-024 아티스트별 공연 목록 조회
// ========================================

export async function getArtistConcerts(_artistId, _type, _page = 1) {
    // 공연 목록 API 연동 대기
    return {
        pending: true,
        concerts: [],
        hasMore: false
    };
}


// ========================================
// 공연 목록 정렬
// ========================================

export function sortConcerts(concerts, type) {

    const results = [...concerts];

    results.sort((a, b) => {

        const dateA = a.concertDate ?? "";
        const dateB = b.concertDate ?? "";

        // 날짜 미확인 공연은 마지막에 표시
        if (!dateA && !dateB) return 0;
        if (!dateA) return 1;
        if (!dateB) return -1;

        // 다가오는 공연: 오름차순
        if (type === "upcoming") {
            return dateA.localeCompare(dateB);
        }

        // 지난 공연: 내림차순
        return dateB.localeCompare(dateA);
    });

    return results;
}


// ========================================
// SCR-003 아티스트별 예정 및 지난 공연 조회
// ========================================

export async function getApiArtistConcerts(
    artistId,
    period = "upcoming",
    limit = 3
) {

    const response = await fetchArtistConcerts(
        artistId,
        period,
        limit
    );

    // 응답 실패 처리
    if (!response.success) {
        throw new Error(
            response.message ||
            "공연 목록 조회에 실패했습니다."
        );
    }

    // 응답 데이터 구조 확인
    if (!Array.isArray(response.data?.items)) {
        throw new Error(
            "공연 목록 형식이 올바르지 않습니다."
        );
    }

    return response.data.items;
}