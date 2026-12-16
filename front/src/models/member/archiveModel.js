import {
    getArchiveStats,
    getArchiveUpcoming,
    getArchiveRecords
} from "../../api/archiveApi";


// 개인 활동 통계 조회
export async function getApiArchiveStats() {

    const response = await getArchiveStats();

    if (!response.success) {
        throw new Error(
            response.message ||
            "활동 통계를 불러오지 못했습니다."
        );
    }

    const data = response.data;

    if (!data || typeof data !== "object" || Array.isArray(data)) {
        throw new Error(
            "활동 통계 응답 형식이 올바르지 않습니다."
        );
    }

    return {
        favoriteCount: data.favoriteCount ?? null,
        recordCount: data.recordCount ?? null,
        upcomingCount: data.upcomingCount ?? null,
        attendedCount: data.attendedCount ?? null,
        partial: data.partial === true
    };
}


// 예정 공연 및 예매 조회
export async function getApiArchiveUpcoming() {

    const response = await getArchiveUpcoming();

    if (!response.success) {
        throw new Error(
            response.message ||
            "예정 일정을 불러오지 못했습니다."
        );
    }

    const data = response.data;

    if (
        !Array.isArray(data?.concerts) ||
        !Array.isArray(data?.tickets)
    ) {
        throw new Error(
            "예정 일정 응답 형식이 올바르지 않습니다."
        );
    }

    return {
        concerts: data.concerts,
        tickets: data.tickets,
        partial: data.partial === true
    };
}


// 나의 기록 조회
export async function getApiArchiveRecords(params = {}) {

    const response = await getArchiveRecords(params);

    if (!response.success) {
        throw new Error(
            response.message ||
            "기록을 불러오지 못했습니다."
        );
    }

    const data = response.data;

    if (
        !Array.isArray(data?.items) ||
        !Number.isInteger(data?.totalCount)
    ) {
        throw new Error(
            "응답 형식이 올바르지 않습니다."
        );
    }

    return {
        items: data.items,
        totalCount: data.totalCount,
        partial: data.partial === true
    };
}