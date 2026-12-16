
import {
    getApiSessionSetlist,
    getConcertReviewData
} from "../concert/concertModel";


// ========================================
// 1. 실제 DB 식별자 확인
// ========================================

function isDatabaseId(value) {

    return (
        Number.isInteger(value) &&
        value > 0
    );
}


// ========================================
// 2. 조회 가능한 공연 회차 정렬
// ========================================

export function getAdminReadableSessions(
    sessions = []
) {

    return sessions

        // 실제 저장된 공연 회차만 조회
        .filter(session =>

            isDatabaseId(session.sessionId) &&

            Boolean(session.concertDate)

        )

        // 공연 날짜 및 시작 시간 오름차순
        .sort((a, b) => {

            const dateA =
                `${a.concertDate}T${a.startTime ?? ""}`;

            const dateB =
                `${b.concertDate}T${b.startTime ?? ""}`;

            return dateA.localeCompare(dateB);

        });
}


// ========================================
// 3. No.11 회차별 세트리스트 조회
// ========================================

export async function getAdminSessionSetlist(
    concertId,
    sessionId,
    config = {}
) {

    // 신규 입력 행의 임시 ID 조회 방지
    if (
        !isDatabaseId(concertId) ||
        !isDatabaseId(sessionId)
    ) {

        throw new Error(
            "저장된 공연 회차만 조회할 수 있습니다."
        );
    }


    // 외부 API 호출을 고려한 timeout 설정
    const items = await getApiSessionSetlist(
        concertId,
        sessionId,
        {
            ...config,
            timeout: 15000
        }
    );


    // 세트리스트 구간 및 연주 순서 정렬
    return [...items].sort((a, b) => {

        const sectionA = a.sectionOrder ?? 0;

        const sectionB = b.sectionOrder ?? 0;

        if (sectionA !== sectionB) {

            return sectionA - sectionB;

        }

        return a.order - b.order;

    });
}


// ========================================
// 4. No.12 공개 공연 후기 조회
// ========================================

export async function getAdminConcertReviews(
    concertId,
    config = {}
) {

    if (!isDatabaseId(concertId)) {

        throw new Error(
            "저장된 공연만 조회할 수 있습니다."
        );
    }


    // 다른 사용자의 공개 후기 조회
    const data = await getConcertReviewData(
        concertId,
        "others",
        config
    );


    return {

        // 비공개 후기 표시 방지
        items: data.items.filter(review =>

            review.isPublic === true

        ),

        // 일부 후기 조회 실패 여부
        partial: data.partial

    };
}
