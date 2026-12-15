
import {
    getCalendarEvents as fetchCalendarEvents,
    getHomeSummary as fetchHomeSummary
} from "../../api/concertApi";


// ========================================
// SCR-001 메인 화면 Model
// ========================================


// ========================================
// 공연 캘린더 일정 조회
// ========================================

export async function getCalendarEvents(
    startDate,
    endDate
) {

    const response = await fetchCalendarEvents(
        startDate.slice(0, 10),
        endDate.slice(0, 10)
    );


    // API 응답 성공 여부 확인
    if (!response.success) {

        throw new Error(
            response.message ||
            "일정 정보를 불러올 수 없습니다."
        );

    }


    // API 응답 형식 확인
    const items = response.data?.items;

    if (!Array.isArray(items)) {

        throw new Error(
            "캘린더 응답 형식이 올바르지 않습니다."
        );

    }


    // 캘린더 컴포넌트에서 사용하는 데이터 형식으로 변환
    const events = items.map(item => ({

        ...item,

        // CONCERT / TICKET → concert / ticket
        type: item.eventType.toLowerCase(),

        // 공연 및 예매 시작 일시
        start: item.startTime
            ? `${item.date}T${item.startTime}`
            : item.date,

        // 출연 아티스트명
        artistName: (item.artists ?? [])
            .map(artist => artist.name)
            .filter(Boolean)
            .join(", "),

        // 즐겨찾기 여부
        isFavorite: item.isFavorite === true,

        // 본인의 공연 관람 기록 여부
        attended:
            item.eventType === "CONCERT" &&
            item.hasReview === true

    }));


    return {
        pending: false,
        events
    };

}


// ========================================
// 메인 화면 요약 정보 조회
// ========================================

export async function getHomeSummary() {

    const response = await fetchHomeSummary();


    // API 응답 성공 여부 확인
    if (!response.success) {

        throw new Error(
            response.message ||
            "메인 화면 정보를 불러올 수 없습니다."
        );

    }


    const data = response.data;


    // API 응답 형식 확인
    if (
        !Array.isArray(data?.tickets) ||
        !Array.isArray(data?.concerts) ||
        !Array.isArray(data?.reviews)
    ) {

        throw new Error(
            "메인 화면 응답 형식이 올바르지 않습니다."
        );

    }


    return {

        pending: false,

        tickets: data.tickets,

        concerts: data.concerts,

        reviews: data.reviews

    };

}


// ========================================
// 다가오는 예매 및 공연 정렬
// ========================================

export function sortUpcomingSchedules(
    items,
    dateKey,
    isLoggedIn
) {

    const results = [...items];

    results.sort((a, b) => {

        // 로그인 회원: 즐겨찾기 아티스트 우선
        if (isLoggedIn) {

            const favoriteA = a.isFavorite ? 1 : 0;
            const favoriteB = b.isFavorite ? 1 : 0;

            if (favoriteA !== favoriteB) {

                return favoriteB - favoriteA;

            }

        }


        // 일정일 오름차순
        const dateA = a[dateKey] ?? "";
        const dateB = b[dateKey] ?? "";


        // 날짜 미확인 일정은 마지막으로 이동
        if (!dateA && !dateB) return 0;

        if (!dateA) return 1;

        if (!dateB) return -1;


        return dateA.localeCompare(dateB);

    });


    // 최대 5건 반환
    return results.slice(0, 5);

}


// ========================================
// 나의 최근 공연 후기
// ========================================

export function getRecentReviews(
    reviews,
    isLoggedIn
) {

    // 비회원에게는 표시하지 않음
    if (!isLoggedIn) {

        return [];

    }


    const results = [...reviews];


    // 작성일 내림차순
    results.sort((a, b) =>

        (b.createdAt ?? "")
            .localeCompare(a.createdAt ?? "")

    );


    // 최대 3건 반환
    return results.slice(0, 3);

}


// ========================================
// 캘린더 일정 검색 및 필터링
// ========================================

export function filterCalendarEvents(
    events,
    keyword,
    favoriteOnly,
    isLoggedIn
) {

    const query = keyword.trim().toLowerCase();


    return events.filter(event => {

        // 즐겨찾기 아티스트 필터
        if (
            isLoggedIn &&
            favoriteOnly &&
            !event.isFavorite
        ) {

            return false;

        }


        // 검색어가 없는 경우
        if (!query) {

            return true;

        }


        // 공연명 및 아티스트명 검색
        return (

            (event.title ?? "")
                .toLowerCase()
                .includes(query) ||

            (event.artistName ?? "")
                .toLowerCase()
                .includes(query)

        );

    });

}
