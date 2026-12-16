
import {
    getAdminConcerts as fetchAdminConcerts
} from "../../api/adminApi";


// ========================================
// No.05 SCR-020 관리자 공연 목록 조회
// ========================================

export async function getAdminConcerts(
    filter = "ALL",
    config = {}
) {

    const data = await fetchAdminConcerts(
        filter,
        config
    );


    // 응답 데이터 검증
    if (
        !Array.isArray(data?.items) ||
        !Number.isInteger(data.totalCount) ||
        !Number.isInteger(data.unlinkedCount)
    ) {

        throw new Error(
            "공연 목록 데이터 형식이 올바르지 않습니다."
        );

    }


    // 서버 응답 데이터 변환
    return {

        items: data.items.map(concert => ({

            concertId: concert.concertId,

            title: concert.title ?? null,

            artists: concert.artists ?? [],

            startDate: concert.startDate ?? null,

            endDate: concert.endDate ?? null,

            venue: concert.venue ?? null,

            status: concert.status,

            linkStatus: concert.linkStatus

        })),

        totalCount: data.totalCount,

        unlinkedCount: data.unlinkedCount

    };
}
