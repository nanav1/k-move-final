
import {
    createAdminConcert,
    updateAdminConcert
} from "../../api/adminApi";

import {
    getConcertDetail
} from "../../api/concertApi";

import {
    searchMusic
} from "../../api/musicApi";


// ========================================
// 1. 공연 상태
// ========================================

export const concertStatusLabels = {
    UPCOMING: "공연 예정",
    ONGOING: "진행 중",
    ENDED: "종료",
    POSTPONED: "연기",
    CANCELED: "취소",
    UNKNOWN: "미확인"
};

const ticketStatuses = [
    "UPCOMING",
    "ONGOING",
    "ENDED",
    "CANCELED",
    "UNKNOWN"
];


// ========================================
// 2. 신규 입력 행 식별자
// DB PK가 아닌 화면 내부 임시 키
// ========================================

let nextKey = 0;

export function newKey(prefix = "new") {

    nextKey += 1;

    return `${prefix}-${nextKey}`;
}

function isDatabaseId(value) {

    return (
        Number.isInteger(value) &&
        value > 0
    );
}


// ========================================
// 3. 신규 입력 데이터
// ========================================

export const newArtist = () => ({
    key: newKey("new-artist"),
    concertArtistId: null,
    name: "",
    artistId: null
});

export const newSession = () => ({
    sessionId: newKey("new-session"),
    concertDate: "",
    startTime: "",
    endTime: "",
    venue: "",
    region: "",
    status: "UNKNOWN"
});

export const newTicket = () => ({
    ticketId: newKey("new-ticket"),
    type: "GENERAL",
    startDate: "",
    endDate: "",
    platform: "",
    bookingUrl: "",
    conditions: "",
    sessionId: "",
    status: "UNKNOWN",
    prices: []
});

export const newPrice = () => ({
    key: newKey("new-price"),
    seatType: "",
    price: "",
    currency: "KRW"
});

export function newConcert() {

    return {
        editVersion: null,

        concert: {
            concertId: null,
            title: "",
            subtitle: "",
            tourName: "",
            startDate: "",
            endDate: "",
            venue: "",
            region: "",
            address: "",
            organizer: "",
            imageUrl: "",
            status: "UNKNOWN",
            artists: [],
            source: "",
            sourceUrl: "",
            autoUpdate: false
        },

        sessions: [],
        tickets: [],
        sources: []
    };
}


// ========================================
// 4. 공통 API 응답 확인
// ========================================

function unwrapResponse(response) {

    if (response?.success !== true) {

        const error = new Error(
            response?.message ||
            "데이터 조회에 실패했습니다."
        );

        error.code = response?.code;

        throw error;
    }

    return response.data;
}


// ========================================
// 5. 날짜 및 시간 변환
// ========================================

function nullable(value) {

    if (value == null) return null;

    const text = String(value).trim();

    return text === "" ? null : text;
}


// 서버 KST 일시 → datetime-local
function toLocalDateTime(value) {

    if (!value) return "";

    // 서버 계약: ISO 8601 +09:00
    if (!value.endsWith("+09:00")) {

        throw new Error(
            "서버 일시의 시간대를 확인해주세요."
        );
    }

    return value.slice(0, -6);
}


// datetime-local → KST ISO 8601
function toKstDateTime(value) {

    if (!value) return null;

    if (
        !/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(:\d{2})?$/.test(value)
    ) {

        throw new Error(
            "날짜와 시간을 확인해주세요."
        );
    }

    const dateTime = value.length === 16
        ? `${value}:00`
        : value;

    return `${dateTime}+09:00`;
}


// HH:mm → HH:mm:ss
function normalizeTime(value) {

    if (!value) return null;

    return value.length === 5
        ? `${value}:00`
        : value;
}


// ========================================
// 6. 관리자 공연 상세 조회
// ========================================

export async function getAdminConcert(id) {

    const concertId = Number(id);

    if (!isDatabaseId(concertId)) {

        throw new Error(
            "올바른 공연 ID가 아닙니다."
        );
    }

    const response =
        await getConcertDetail(concertId);

    const data = unwrapResponse(response);


    // 관리자 확장 응답 확인
    if (
        !data?.concert ||
        !/^[a-f0-9]{64}$/.test(
            data.editVersion ?? ""
        ) ||
        typeof data.concert.autoUpdate !== "boolean" ||
        !Array.isArray(data.concert.artists) ||
        !Array.isArray(data.sessions) ||
        !Array.isArray(data.ticketSchedules) ||
        !Array.isArray(data.ticketPrices) ||
        !Array.isArray(data.sources)
    ) {

        throw new Error(
            "관리자용 공연 상세 데이터가 아직 제공되지 않습니다."
        );
    }


    // 실제 DB 식별자 확인
    if (
        data.concert.concertId !== concertId ||
        data.concert.artists.some(
            item => !isDatabaseId(item.concertArtistId)
        ) ||
        data.sessions.some(
            item => !isDatabaseId(item.sessionId)
        ) ||
        data.ticketSchedules.some(
            item => !isDatabaseId(item.ticketScheduleId)
        )
    ) {

        throw new Error(
            "공연 상세 데이터의 식별자를 확인해주세요."
        );
    }


    // 좌석별 가격 그룹화
    const priceMap = new Map();

    for (const price of data.ticketPrices) {

        const prices =
            priceMap.get(price.ticketScheduleId)
            ?? [];

        prices.push({
            ...price,
            key: newKey("price")
        });

        priceMap.set(
            price.ticketScheduleId,
            prices
        );
    }


    return {

        // 수정 충돌 검증용 서버 버전
        editVersion: data.editVersion,

        concert: {
            ...data.concert,

            artists: data.concert.artists.map(
                artist => ({
                    ...artist,
                    key: `artist-${artist.concertArtistId}`
                })
            )
        },


        // 기존 회차 정보 보존
        sessions: data.sessions.map(session => ({
            ...session,

            // 기존 UI 입력 키 유지
            // 날짜를 포함한 종료 일시
            endTime:
                toLocalDateTime(session.endAt)
        })),


        // 기존 UI의 tickets 구조로 변환
        tickets: data.ticketSchedules.map(ticket => ({

            ...ticket,

            ticketId:
                ticket.ticketScheduleId,

            type:
                ticket.ticketType,

            startDate:
                toLocalDateTime(ticket.startAt),

            endDate:
                toLocalDateTime(ticket.endAt),

            platform:
                ticket.provider,

            bookingUrl:
                ticket.ticketUrl,

            sessionId:
                ticket.sessionId ?? "",

            prices:
                priceMap.get(ticket.ticketScheduleId)
                ?? []

        })),

        // 수정 요청에서는 보내지 않고 보존
        sources: structuredClone(data.sources)
    };
}


// ========================================
// 7. 실제 아티스트 검색
// ========================================

export async function searchAdminArtists(
    keyword,
    signal
) {

    const query = keyword.trim();

    if (!query) return [];

    const response = await searchMusic(
        "artist",
        query,
        {
            timeout: 15000,
            signal
        }
    );

    const data = unwrapResponse(response);

    if (!Array.isArray(data?.items)) {

        throw new Error(
            "아티스트 검색 결과 형식이 올바르지 않습니다."
        );
    }

    return data.items;
}


// ========================================
// 8. 입력값 검증
// ========================================

function checkRange(start, end, label) {

    if (start && end && start > end) {

        throw new Error(
            `${label} 종료 값은 시작 값보다 빠를 수 없습니다.`
        );
    }
}

function checkUrl(value) {

    if (!value) return;

    let url;

    try {

        url = new URL(value);

    } catch {

        throw new Error(
            "올바른 URL을 입력해주세요."
        );
    }

    if (
        !["http:", "https:"].includes(
            url.protocol
        )
    ) {

        throw new Error(
            "HTTP 또는 HTTPS URL만 입력할 수 있습니다."
        );
    }
}

function checkStatus(value, allowed) {

    if (!allowed.includes(value)) {

        throw new Error(
            "상태값을 확인해주세요."
        );
    }
}


// ========================================
// 9. 실제 제거된 기존 DB ID 계산
// ========================================

function getRemovedIds(
    original,
    current,
    field
) {

    const currentIds = new Set(
        current
            .map(item => item[field])
            .filter(isDatabaseId)
    );

    return original
        .map(item => item[field])
        .filter(isDatabaseId)
        .filter(id => !currentIds.has(id));
}


// ========================================
// 10. 공연 등록·수정 요청 생성
// ========================================

export function buildConcertRequest(
    data,
    original = null
) {

    const editing = original != null;

    const concert = data.concert;

    const title = nullable(concert.title);

    const statuses =
        Object.keys(concertStatusLabels);


    if (!title) {

        throw new Error(
            "공연명을 입력해주세요."
        );
    }

    checkStatus(concert.status, statuses);

    checkRange(
        concert.startDate,
        concert.endDate,
        "공연 기간"
    );

    checkUrl(nullable(concert.imageUrl));


    // ========================================
    // 아티스트 관계
    // ========================================

    const linkedArtists = new Set();

    const artists = concert.artists.map(artist => {

        const name = nullable(artist.name);

        const artistId =
            nullable(artist.artistId);

        if (!name) {

            throw new Error(
                "아티스트 원문 명칭을 입력해주세요."
            );
        }

        if (artistId) {

            if (
                !/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(
                    artistId
                )
            ) {

                throw new Error(
                    "아티스트 연결 정보를 확인해주세요."
                );
            }

            if (linkedArtists.has(artistId)) {

                throw new Error(
                    "동일한 아티스트가 중복 연결되었습니다."
                );
            }

            linkedArtists.add(artistId);
        }

        return {

            ...(editing &&
                isDatabaseId(artist.concertArtistId)
                ? {
                    concertArtistId:
                        artist.concertArtistId
                }
                : {}),

            artistId,

            name
        };
    });


    // ========================================
    // 공연 회차
    // ========================================

    const sessions = data.sessions.map(session => {

        if (!session.concertDate) {

            throw new Error(
                "공연 회차 날짜를 입력해주세요."
            );
        }

        checkStatus(session.status, statuses);

        const startTime =
            normalizeTime(session.startTime);

        const endAt =
            toKstDateTime(session.endTime);

        if (endAt) {

            if (
                endAt.slice(0, 10) <
                session.concertDate
            ) {

                throw new Error(
                    "회차 종료일을 확인해주세요."
                );
            }

            if (
                startTime &&
                endAt <
                    `${session.concertDate}T${startTime}+09:00`
            ) {

                throw new Error(
                    "회차 종료 일시는 시작보다 빠를 수 없습니다."
                );
            }
        }

        return {

            ...(isDatabaseId(session.sessionId)
                ? {
                    sessionId: session.sessionId
                }
                : {
                    clientKey:
                        String(session.sessionId)
                }),

            concertDate:
                session.concertDate,

            startTime,

            endAt,

            venue:
                nullable(session.venue),

            region:
                nullable(session.region),

            status:
                session.status
        };
    });


    // ========================================
    // 예매 정보 및 가격
    // ========================================

    const ticketSchedules = data.tickets.map(
        ticket => {

            const startAt =
                toKstDateTime(ticket.startDate);

            const endAt =
                toKstDateTime(ticket.endDate);

            checkRange(
                startAt,
                endAt,
                "예매 기간"
            );

            checkUrl(
                nullable(ticket.bookingUrl)
            );

            checkStatus(
                ticket.status,
                ticketStatuses
            );

            const ticketType =
                nullable(ticket.type);

            if (
                ticketType &&
                !["PRESALE", "GENERAL", "OTHER"]
                    .includes(ticketType)
            ) {

                throw new Error(
                    "예매 유형을 확인해주세요."
                );
            }


            // 기존 실제 회차 ID 또는 신규 임시 키
            const selectedSession =
                ticket.sessionId === "" ||
                ticket.sessionId == null

                    ? null

                    : data.sessions.find(
                        session =>
                            String(session.sessionId) ===
                            String(ticket.sessionId)
                    );

            if (
                ticket.sessionId != null &&
                ticket.sessionId !== "" &&
                !selectedSession
            ) {

                throw new Error(
                    "예매 정보의 관련 회차를 확인해주세요."
                );
            }


            // 공연 전체 예매: 두 값 모두 null
            let sessionId = null;
            let sessionKey = null;

            if (selectedSession) {

                if (
                    isDatabaseId(
                        selectedSession.sessionId
                    )
                ) {

                    sessionId =
                        selectedSession.sessionId;

                } else {

                    sessionKey =
                        String(
                            selectedSession.sessionId
                        );
                }
            }


            // 좌석별 가격 검증
            const priceKeys = new Set();

            const prices = ticket.prices.map(price => {

                const seatType =
                    nullable(price.seatType);

                const currency =
                    nullable(price.currency);

                const amount =
                    Number(price.price);

                if (
                    !seatType ||
                    nullable(price.price) == null ||
                    !Number.isFinite(amount) ||
                    amount < 0 ||
                    !/^[A-Z]{3}$/.test(currency ?? "")
                ) {

                    throw new Error(
                        "좌석 등급, 가격 및 통화를 확인해주세요."
                    );
                }

                const key =
                    `${seatType}:${currency}`;

                if (priceKeys.has(key)) {

                    throw new Error(
                        "동일한 좌석 등급과 통화가 중복되었습니다."
                    );
                }

                priceKeys.add(key);

                return {
                    seatType,
                    price: amount,
                    currency
                };
            });


            return {

                ...(editing &&
                    isDatabaseId(ticket.ticketId)
                    ? {
                        ticketScheduleId:
                            ticket.ticketId
                    }
                    : {}),

                sessionId,
                sessionKey,
                ticketType,
                startAt,
                endAt,

                provider:
                    nullable(ticket.platform),

                ticketUrl:
                    nullable(ticket.bookingUrl),

                conditions:
                    nullable(ticket.conditions),

                status:
                    ticket.status,

                prices
            };
        }
    );


    // ========================================
    // 공통 Request Body
    // ========================================

    const body = {

        concert: {

            title,

            subtitle:
                nullable(concert.subtitle),

            tourName:
                nullable(concert.tourName),

            startDate:
                nullable(concert.startDate),

            endDate:
                nullable(concert.endDate),

            venue:
                nullable(concert.venue),

            region:
                nullable(concert.region),

            address:
                nullable(concert.address),

            organizer:
                nullable(concert.organizer),

            imageUrl:
                nullable(concert.imageUrl),

            status:
                concert.status,

            artists
        },

        sessions,

        ticketSchedules,

        autoUpdate:
            concert.autoUpdate === true
    };


    // ========================================
    // 신규 등록 요청
    // ========================================

    if (!editing) {

        const source =
            nullable(concert.source);

        const sourceUrl =
            nullable(concert.sourceUrl);

        if (Boolean(source) !== Boolean(sourceUrl)) {

            throw new Error(
                "정보 출처와 원본 URL을 함께 입력해주세요."
            );
        }

        checkUrl(sourceUrl);

        body.sources = source
            ? [{ source, sourceUrl }]
            : [];

        return body;
    }


    // ========================================
    // 기존 공연 수정 요청
    // ========================================

    if (
        !/^[a-f0-9]{64}$/.test(
            original.editVersion ?? ""
        )
    ) {

        throw new Error(
            "공연 정보를 다시 조회해주세요."
        );
    }

    body.editVersion = original.editVersion;

    body.removedSessionIds = getRemovedIds(
        original.sessions,
        data.sessions,
        "sessionId"
    );

    body.removedTicketScheduleIds = getRemovedIds(
        original.tickets,
        data.tickets,
        "ticketId"
    );

    body.removedConcertArtistIds = getRemovedIds(
        original.concert.artists,
        concert.artists,
        "concertArtistId"
    );

    // sources와 protectedFields는
    // 수정 요청에 포함하지 않음

    return body;
}


// ========================================
// 11. 실제 공연 등록 및 수정
// ========================================

export async function saveAdminConcert(
    data,
    original = null
) {

    const body = buildConcertRequest(
        data,
        original
    );

    if (original == null) {

        return createAdminConcert(body);
    }

    return updateAdminConcert(
        original.concert.concertId,
        body
    );
}


// ========================================
// 12. 아티스트 연계 상태
// ========================================

export function isLinked(concert) {

    return (

        concert.artists.length > 0 &&

        concert.artists.every(
            artist =>
                artist.linkStatus === "LINKED" &&
                Boolean(artist.artistId)
        )
    );
}


// ========================================
// 13. 기존 ConcertCard 데이터 형식 변환
// ========================================

export function toConcertCard(data) {

    const concert = data.concert;

    return {

        ...concert,

        // 실제 MBID 유지
        artists: concert.artists,

        artistName: concert.artists
            .map(artist => artist.name)
            .filter(Boolean)
            .join(", "),

        concertDate:
            data.sessions[0]?.concertDate
                ?? null,

        startTime:
            data.sessions[0]?.startTime
                ?? null,

        price: data.tickets

            .flatMap(ticket => ticket.prices)

            .map(price =>

                `${price.seatType} ${
                    Number(price.price)
                        .toLocaleString("ko-KR")
                }${
                    price.currency === "KRW"
                        ? "원"
                        : ` ${price.currency}`
                }`

            )

            .join(" / ") || null

    };
}
