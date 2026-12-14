// ========================================
// SCR-001 메인 화면 Model
// ========================================


// 공연 캘린더 일정 조회
export async function getCalendarEvents(
    _startDate,
    _endDate,
    _memberId = null
) {
    // 공연 및 예매 일정 API 연동 대기
    return {
        pending: true,
        events: []
    };
}


// 메인 화면 요약 정보 조회
export async function getHomeSummary(_memberId = null) {
    // 예매·공연·후기 API 연동 대기
    return {
        pending: true,
        tickets: [],
        concerts: [],
        reviews: []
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

export function getRecentReviews(reviews, isLoggedIn) {

    // 비회원에게는 표시하지 않음
    if (!isLoggedIn) {
        return [];
    }

    const results = [...reviews];

    // 작성일 내림차순
    results.sort((a, b) =>
        (b.createdAt ?? "").localeCompare(a.createdAt ?? "")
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
        if (isLoggedIn && favoriteOnly && !event.isFavorite) {
            return false;
        }

        // 검색어가 없는 경우
        if (!query) {
            return true;
        }

        // 공연명 및 아티스트명 검색
        return (
            (event.title ?? "").toLowerCase().includes(query) ||
            (event.artistName ?? "").toLowerCase().includes(query)
        );
    });
}