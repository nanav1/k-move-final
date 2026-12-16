
// SCR-020 관리자 공연 관리 Model
// API 연동 전 화면 검증용 Mock 데이터


// ========================================
// 1. 공연 상태
// ========================================

const statuses = [
    "UPCOMING",
    "ONGOING",
    "ENDED",
    "POSTPONED",
    "CANCELED",
    "UNKNOWN"
];

export const concertStatusLabels = {
    UPCOMING: "공연 예정",
    ONGOING: "진행 중",
    ENDED: "종료",
    POSTPONED: "연기",
    CANCELED: "취소",
    UNKNOWN: "미확인"
};


// ========================================
// 2. 아티스트 검색용 Mock 데이터
// ========================================

export const mockArtists = [
    {
        artistId: "mock-artist-a",
        name: "Artist A"
    },
    {
        artistId: "mock-artist-b",
        name: "Artist B"
    },
    {
        artistId: "mock-artist-c",
        name: "Artist C"
    }
];


// 임시 식별자 생성
let nextKey = 100;

export function newKey() {
    return `mock-${nextKey++}`;
}


// ========================================
// 3. 신규 입력 데이터
// ========================================

// 아티스트
export const newArtist = () => ({
    key: newKey(),
    name: "",
    artistId: ""
});


// 공연 회차
export const newSession = () => ({
    sessionId: newKey(),
    concertDate: "",
    startTime: "",
    endTime: "",
    venue: "",
    region: "",
    status: "UNKNOWN"
});


// 예매 정보
export const newTicket = () => ({
    ticketId: newKey(),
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


// 티켓 가격
export const newPrice = () => ({
    key: newKey(),
    seatType: "",
    price: "",
    currency: "KRW"
});


// 신규 공연
export function newConcert() {

    return {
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
        setlist: []
    };
}


// ========================================
// 4. 공연 Mock 데이터 생성
// ========================================

function fixture(
    id,
    title,
    artist,
    date,
    venue,
    linked
) {

    const data = newConcert();

    Object.assign(data.concert, {
        concertId: id,
        title,
        startDate: date,
        endDate: date,
        venue,
        status: "UPCOMING",

        artists: [
            {
                key: newKey(),
                name: artist.name,
                artistId: linked
                    ? artist.artistId
                    : ""
            }
        ],

        source: "멜론티켓",
        autoUpdate: true
    });


    // 확인된 공연 회차 및 예매 정보 예시
    if (id === 5) {

        const session = {
            ...newSession(),
            concertDate: date,
            startTime: "18:00",
            venue,
            status: "UPCOMING"
        };

        data.sessions.push(session);

        data.tickets.push(
            {
                ...newTicket(),
                type: "PRESALE",
                platform: "멜론티켓",
                startDate: "2026-12-20T20:00",
                sessionId: session.sessionId,
                status: "UPCOMING",

                prices: [
                    {
                        ...newPrice(),
                        seatType: "일반석",
                        price: 110000
                    }
                ]
            },
            {
                ...newTicket(),
                platform: "멜론티켓",
                startDate: "2026-12-22T20:00",
                sessionId: session.sessionId,
                status: "UPCOMING"
            }
        );
    }

    return data;
}


// 공연 관리 목록
let records = [
    fixture(
        5,
        "J-POP LIVE 2027",
        mockArtists[0],
        "2027-01-16",
        "올림픽홀",
        true
    ),
    fixture(
        6,
        "ASIA TOUR 2027",
        mockArtists[1],
        "2027-02-07",
        "",
        false
    ),
    fixture(
        7,
        "SPECIAL LIVE",
        mockArtists[2],
        "2027-03-10",
        "서울",
        true
    )
];

let nextId = 8;


// ========================================
// 5. 아티스트 연계 상태 확인
// ========================================

export function isLinked(concert) {

    return (
        concert.artists.length > 0 &&
        concert.artists.every(
            artist => Boolean(artist.artistId)
        )
    );
}


// ========================================
// 6. 공연 목록 조회
// ========================================

export async function getAdminConcerts() {

    return structuredClone(
        records.map(record => record.concert)
    );
}


// ========================================
// 7. 개별 공연 상세 조회
// ========================================

export async function getAdminConcert(id) {

    const data = records.find(
        record =>
            String(record.concert.concertId) ===
            String(id)
    );

    if (!data) {
        throw new Error(
            "공연 정보를 찾을 수 없습니다."
        );
    }

    return structuredClone(data);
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

    if (!["http:", "https:"].includes(url.protocol)) {
        throw new Error(
            "HTTP 또는 HTTPS URL만 입력할 수 있습니다."
        );
    }
}


// ========================================
// 9. 공연 등록 및 수정
// ========================================

export async function saveAdminConcert(
    data,
    id = null
) {

    const copy = structuredClone(data);
    const concert = copy.concert;

    concert.title = concert.title.trim();


    // 공연명 검증
    if (!concert.title) {
        throw new Error("공연명을 입력해주세요.");
    }


    // 공연 상태 검증
    if (!statuses.includes(concert.status)) {
        throw new Error("공연 상태를 확인해주세요.");
    }


    // 공연 기간 및 URL 검증
    checkRange(
        concert.startDate,
        concert.endDate,
        "공연 기간"
    );

    checkUrl(concert.imageUrl);
    checkUrl(concert.sourceUrl);


    // 아티스트 검증
    for (const artist of concert.artists) {

        artist.name = artist.name.trim();

        if (!artist.name) {
            throw new Error(
                "아티스트 원문 명칭을 입력해주세요."
            );
        }

        if (
            artist.artistId &&
            !mockArtists.some(
                item =>
                    item.artistId === artist.artistId
            )
        ) {
            throw new Error(
                "아티스트 연결을 확인해주세요."
            );
        }
    }


    // 공연 회차 검증
    for (const session of copy.sessions) {

        if (!session.concertDate) {
            throw new Error(
                "확인된 공연 회차 날짜를 입력해주세요."
            );
        }

        if (!statuses.includes(session.status)) {
            throw new Error(
                "회차 상태를 확인해주세요."
            );
        }
    }


    // 예매 정보 검증
    for (const ticket of copy.tickets) {

        checkRange(
            ticket.startDate,
            ticket.endDate,
            "예매 기간"
        );

        checkUrl(ticket.bookingUrl);


        if (
            ticket.sessionId &&
            !copy.sessions.some(
                session =>
                    String(session.sessionId) ===
                    String(ticket.sessionId)
            )
        ) {
            throw new Error(
                "예매 정보의 관련 회차를 확인해주세요."
            );
        }


        // 티켓 가격 검증
        for (const price of ticket.prices) {

            if (
                !price.seatType.trim() ||
                price.price === "" ||
                price.price == null ||
                !Number.isFinite(Number(price.price)) ||
                Number(price.price) < 0 ||
                !/^[A-Z]{3}$/.test(price.currency)
            ) {
                throw new Error(
                    "좌석 등급, 가격 및 통화를 확인해주세요."
                );
            }

            price.price = Number(price.price);
        }
    }


    // 신규 공연 등록
    if (id == null) {

        concert.concertId = nextId++;

        records = [
            ...records,
            copy
        ];

    } else {

        // 기존 공연 수정
        const existing = records.find(
            record =>
                String(record.concert.concertId) ===
                String(id)
        );

        if (!existing) {
            throw new Error(
                "수정할 공연이 없습니다."
            );
        }

        concert.concertId =
            existing.concert.concertId;

        records = records.map(record =>
            String(record.concert.concertId) ===
            String(id)
                ? copy
                : record
        );
    }

    return structuredClone(copy);
}


// ========================================
// 10. 기존 ConcertCard 데이터 형식 변환
// ========================================

export function toConcertCard(data) {

    const concert = data.concert;

    return {
        ...concert,

        // Mock 아티스트의 실제 상세 이동 방지
        artists: concert.artists.map(artist => ({
            ...artist,
            artistId: null
        })),

        artistId: null,

        artistName: concert.artists
            .map(artist => artist.name)
            .join(", "),

        concertDate:
            data.sessions[0]?.concertDate
                ? [
                    data.sessions[0].concertDate,
                    data.sessions[0].startTime
                ].filter(Boolean).join("T")
                : null,

        price: data.tickets
            .flatMap(ticket => ticket.prices)
            .map(price =>
                `${price.seatType} ${
                    Number(price.price)
                        .toLocaleString("ko-KR")
                }${
                    price.currency === "KRW"
                        ? "원"
                        : " " + price.currency
                }`
            )
            .join(" / ") || null
    };
}
