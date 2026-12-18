import {
    getArtistConcerts as fetchArtistConcerts,
    getConcertDetail as fetchConcertDetail,
    getExternalConcertDetail as fetchExternalConcertDetail,
    getSessionSetlist as fetchSessionSetlist,
    getConcertReviews as fetchConcertReviews,
    importExternalConcert as requestExternalConcertImport,
    resolveSetlistSong as fetchResolvedSetlistSong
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
// 예매 유형 표시명
// ========================================

const ticketTypes = {
    PRESALE: "선예매",
    GENERAL: "일반예매",
    OTHER: "기타"
};


// ========================================
// 공연 상세 조회
// ========================================

export async function getConcertDetail(
    concertId,
    external = false
) {

    // 개발 환경의 화면 확인용 데이터
    if (
        import.meta.env.DEV &&
        concertId === "preview"
    ) {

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


    // 국내 DB 공연 또는 외부 공연 조회
    const response = external
        ? await fetchExternalConcertDetail(concertId)
        : await fetchConcertDetail(concertId);


    // API 응답 실패 처리
    if (!response.success) {

        throw new Error(
            response.message ||
            "공연 상세 조회에 실패했습니다."
        );
    }


    // 응답 데이터 구조 확인
    const data = response.data;

    if (
        !data?.concert ||
        !Array.isArray(data.sessions) ||
        !Array.isArray(data.ticketSchedules) ||
        !Array.isArray(data.ticketPrices)
    ) {

        throw new Error(
            "공연 정보 형식이 올바르지 않습니다."
        );
    }


    // ========================================
    // 공연 회차 데이터 변환
    // ========================================

    const sessions = data.sessions.map(session => ({

        ...session,

        concertId: data.concert.concertId,

        // 날짜와 시간이 모두 존재하는 경우 결합
        concertDate: session.concertDate
            ? (
                session.startTime
                    ? `${session.concertDate}T${session.startTime}`
                    : session.concertDate
            )
            : null

    }));


    // ========================================
    // 공연 기본 정보 변환
    // ========================================

    const concert = {

        ...data.concert,

        // 대표 아티스트 ID
        artistId:
            data.concert.artists?.[0]?.artistId ?? null,

        // 복수 아티스트 이름 결합
        artistName: (data.concert.artists ?? [])
            .map(artist => artist.name)
            .filter(Boolean)
            .join(", "),

        // 실제 등록된 공연 회차 일시
        concertDate:
            sessions.find(session => session.concertDate)
                ?.concertDate ?? null,

        // 좌석별 티켓 가격
        price: data.ticketPrices
            .map(item => {

                const price = item.price == null
                    ? "미등록"
                    : item.price.toLocaleString("ko-KR") +
                        (
                            item.currency === "KRW"
                                ? "원"
                                : ` ${item.currency ?? ""}`
                        );

                return `${item.seatType ?? ""} ${price}`.trim();

            })
            .join(" / ") || null,

        // 예매 일정별 가격 원본 유지
        ticketPrices: data.ticketPrices,

        // 공연 정보 출처
        sources: data.sources ?? []

    };


    // ========================================
    // 예매 일정 데이터 변환
    // ========================================

    const tickets = data.ticketSchedules.map(ticket => ({

        ...ticket,

        // 예매 일정 식별자
        ticketId: ticket.ticketScheduleId,

        // 공연 식별자
        concertId: concert.concertId,

        // 예매 유형 표시명
        type: ticketTypes[ticket.ticketType] ?? null,

        // 예매 시작 및 종료 일시
        startDate: ticket.startAt,
        endDate: ticket.endAt,

        // 예매처 및 외부 예매 링크
        platform: ticket.provider,
        bookingUrl: ticket.ticketUrl,

        // 해당 예매 일정의 가격 목록
        prices: data.ticketPrices.filter(price =>
            price.ticketScheduleId === ticket.ticketScheduleId
        )

    }));


    // ========================================
    // Controller에 데이터 반환
    // ========================================

    return {

        preview: false,
        pending: false,

        concert,
        tickets,
        sessions,

        // 외부 공연 상세에 포함된 세트리스트
        setlist: normalizeSetlist(data.setlist),

        setlistAvailability:
            data.setlist?.availability ?? null,

        // 후기 목록은 별도 API로 조회
        reviews: []
    };
}


// ========================================
// 세트리스트 응답 데이터 변환
// 관리자 화면에서도 재사용
// ========================================

export function normalizeSetlist(data) {

    if (!data) return [];

    if (!Array.isArray(data.items)) {

        throw new Error(
            "세트리스트 형식이 올바르지 않습니다."
        );
    }

    return data.items.map(item => ({

        ...item,

        // 공연 회차 식별자
        sessionId: data.sessionId,
        sessionKey: data.sessionKey,

        // 기존 화면에서 사용하는 연주 순서
        order: item.position

    }));
}


// ========================================
// 공연 회차별 세트리스트 API 조회
// ========================================

export async function getApiSessionSetlist(
    concertId,
    sessionId,
    config = {}
) {

    const response = await fetchSessionSetlist(
        concertId,
        sessionId,
        config
    );


    // API 응답 실패 처리
    if (!response.success) {

        throw new Error(
            response.message ||
            "세트리스트 조회에 실패했습니다."
        );
    }


    // 세트리스트 조회 실패
    if (response.data?.availability === "UNAVAILABLE") {

        throw new Error(
            "세트리스트를 불러올 수 없습니다."
        );
    }


    // 등록된 세트리스트 없음
    if (response.data?.availability === "NOT_FOUND") {

        return [];
    }


    // 응답 데이터 구조 확인
    if (!Array.isArray(response.data?.items)) {

        throw new Error(
            "세트리스트 형식이 올바르지 않습니다."
        );
    }

    return normalizeSetlist(response.data);
}


// ========================================
// 선택한 회차의 세트리스트 추출
// ========================================

export function getSessionSetlist(
    setlist,
    sessionId
) {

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
// 공연 후기 응답 데이터 변환
// 기존 DTO와 sessions 배열 형식 모두 지원
// ========================================

export function normalizeConcertReview(review) {

    const sessions = Array.isArray(review.sessions)
        ? review.sessions
        : [];

    return {

        ...review,

        // 서버가 직접 반환한 회차 날짜 우선 사용
        // 명시적으로 null인 경우에도 그대로 보존
        sessionDate: Object.hasOwn(review, "sessionDate")
            ? review.sessionDate
            : sessions
                .map(session => session.concertDate)
                .filter(Boolean)
                .join(", "),

        // 서버가 직접 반환한 회차 번호 우선 사용
        sessionNumber: Object.hasOwn(review, "sessionNumber")
            ? review.sessionNumber
            : sessions.length === 1
                ? sessions[0].sessionNumber ?? null
                : null

    };
}


// ========================================
// 공연 후기 목록 상세 응답 조회
// partial 정보가 필요한 관리자 화면에서도 재사용
// ========================================

export async function getConcertReviewData(
    concertId,
    scope = "others",
    config = {}
) {

    const response = await fetchConcertReviews(
        concertId,
        scope,
        config
    );


    // API 응답 실패 처리
    if (!response.success) {

        throw new Error(
            response.message ||
            "공연 후기 조회에 실패했습니다."
        );
    }


    // 응답 데이터 구조 확인
    if (!Array.isArray(response.data?.items)) {

        throw new Error(
            "공연 후기 형식이 올바르지 않습니다."
        );
    }


    return {

        items: response.data.items.map(
            normalizeConcertReview
        ),

        partial: response.data.partial === true

    };
}


// ========================================
// 공연 후기 목록 조회
// 기존 사용자 화면의 배열 반환 형식 유지
// ========================================

export async function getApiConcertReviews(
    concertId,
    scope = "others",
    config = {}
) {

    const data = await getConcertReviewData(
        concertId,
        scope,
        config
    );

    return data.items;
}


// ========================================
// SCR-024 아티스트별 공연 목록 조회
// ========================================

export async function getArtistConcerts(
    artistId,
    type,
    page = 1,
    countryCode = null
) {

    const response = await fetchArtistConcerts(
        artistId,
        type,
        20,
        page,
        countryCode
    );


    // API 응답 실패 처리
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


    return {

        pending: false,

        // 국내 및 외부 공연 목록
        concerts: response.data.items,

        // 다음 페이지 존재 여부
        hasMore: response.data.hasMore === true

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

        const scheduleA =
            `${dateA} ${a.startTime ?? ""}`;

        const scheduleB =
            `${dateB} ${b.startTime ?? ""}`;


        // 다가오는 공연: 오름차순
        if (type === "upcoming") {

            return scheduleA.localeCompare(scheduleB);
        }


        // 지난 공연: 내림차순
        return scheduleB.localeCompare(scheduleA);
    });

    return results;
}


// ========================================
// SCR-003 아티스트별 예정 및 지난 공연 조회
// ========================================

export async function getApiArtistConcerts(
    artistId,
    period = "upcoming",
    limit = 3,
    countryCode = null
) {

    const response = await fetchArtistConcerts(
        artistId,
        period,
        limit,
        1,
        countryCode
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

// 외부 공연 DB 등록

export async function importExternalConcert(setlistId) {

    // 외부 공연 식별자 검증
    if (
        typeof setlistId !== "string" ||
        !setlistId.trim() ||
        setlistId.length > 100
    ) {

        throw new Error(
            "올바르지 않은 외부 공연 식별자입니다."
        );
    }


    // 외부 공연 등록 API 요청
    const response =
        await requestExternalConcertImport(setlistId);


    // API 응답 실패 처리
    if (!response.success) {

        throw new Error(
            response.message ||
            "공연 정보를 등록하지 못했습니다."
        );
    }


    const data = response.data;


    // 응답 데이터 검증
    if (
        !Number.isInteger(data?.concertId) ||
        data.concertId <= 0 ||

        !Number.isInteger(data?.sessionId) ||
        data.sessionId <= 0 ||

        data.setlistId !== setlistId
    ) {

        throw new Error(
            "공연 등록 정보 형식이 올바르지 않습니다."
        );
    }


    // 등록된 공연 식별자 반환
    return {
        concertId: data.concertId,
        sessionId: data.sessionId,
        setlistId: data.setlistId
    };
}

export async function resolveSetlistSong(
    title,
    artistId,
    artistName
) {

    const response = await fetchResolvedSetlistSong(
        title,
        artistId,
        artistName
    );

    if (!response.success) {
        throw new Error(
            response.message || "곡 조회에 실패했습니다."
        );
    }

    return response.data?.songId ?? null;
}