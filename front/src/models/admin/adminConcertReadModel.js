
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

        .sort((a, b) => {

            // 1. 공연 날짜 오름차순
            const dateOrder =
                a.concertDate.localeCompare(
                    b.concertDate
                );

            if (dateOrder !== 0) {

                return dateOrder;
            }


            // 2. 시작 시간 미확인 회차는 마지막
            if (!a.startTime && b.startTime) {

                return 1;
            }

            if (a.startTime && !b.startTime) {

                return -1;
            }


            // 3. 시작 시간 오름차순
            const timeOrder =
                (a.startTime ?? "").localeCompare(
                    b.startTime ?? ""
                );

            if (timeOrder !== 0) {

                return timeOrder;
            }


            // 4. 동일 일시의 회차 ID 오름차순
            return a.sessionId - b.sessionId;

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

    if (
        !isDatabaseId(concertId) ||
        !isDatabaseId(sessionId)
    ) {

        throw new Error(
            "저장된 공연 회차만 조회할 수 있습니다."
        );
    }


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

        partial: data.partial

    };
}
