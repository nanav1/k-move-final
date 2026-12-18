
import api from "./client";


// ========================================
// 관리자 API 공통 응답 처리
// ========================================

function unwrapResponse(response) {

    const result = response.data;

    if (result?.success !== true) {

        const error = new Error(
            result?.message ||
            "관리자 API 요청에 실패했습니다."
        );

        error.code = result?.code ?? null;
        error.response = response;

        throw error;
    }

    return result.data;
}


// ========================================
// No.02 SCR-017 관리자 대시보드 조회
// ========================================

export async function getAdminDashboard(config = {}) {

    const response = await api.get(
        "/admin/dashboard",
        config
    );

    return unwrapResponse(response);
}


// ========================================
// No.03 수동 공연 수집 실행
// ========================================

export async function executeManualCollection(
    source = "ALL"
) {

    const response = await api.post(
        "/admin/concerts/collect",
        { source }
    );

    return unwrapResponse(response);
}


// ========================================
// No.04 공연 수집 이력 조회
// ========================================

export async function getCollectionLogs(
    page = 1,
    limit = 20,
    config = {}
) {

    const response = await api.get(
        "/admin/concerts/collection-logs",
        {
            ...config,
            params: {
                page,
                limit
            }
        }
    );

    return unwrapResponse(response);
}


// ========================================
// No.05 SCR-020 관리자 공연 목록 조회
// ========================================

export async function getAdminConcerts(
    filter = "ALL",
    config = {}
) {

    const response = await api.get(
        "/admin/concerts",
        {
            ...config,
            params: { filter }
        }
    );

    return unwrapResponse(response);
}


// ========================================
// No.07 공연 신규 등록
// ========================================

export async function createAdminConcert(body) {

    const response = await api.post(
        "/admin/concerts",
        body,
        {
            timeout: 15000
        }
    );

    return unwrapResponse(response);
}


// ========================================
// No.08 공연 정보 수정
// ========================================

export async function updateAdminConcert(
    concertId,
    body
) {

    const response = await api.put(
        `/admin/concerts/${concertId}`,
        body,
        {
            timeout: 15000
        }
    );

    return unwrapResponse(response);
}


// ========================================
// No.13 관리자 작업 이력 조회
// ========================================

export async function getAdminActionLogs(
    page = 1,
    limit = 20,
    config = {}
) {

    const response = await api.get(
        "/admin/action-logs",
        {
            ...config,
            params: {
                page,
                limit
            }
        }
    );

    return unwrapResponse(response);
}

export async function getAdminConcertDetail(concertId, config = {}) {
    const response = await api.get(
        `/admin/concerts/${concertId}`,
        config
    );

    return unwrapResponse(response);
}