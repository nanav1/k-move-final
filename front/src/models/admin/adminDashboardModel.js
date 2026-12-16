
import {
    getAdminDashboard as fetchAdminDashboard,
    getCollectionLogs as fetchCollectionLogs,
    executeManualCollection as requestManualCollection
} from "../../api/adminApi";

import {
    getAdminActionLogsPage,
    formatAdminDateTime
} from "./adminActionLogsModel";


// ========================================
// 수집 출처 표시명
// ========================================

const sourceLabels = {
    MELON: "멜론티켓",
    NOL: "NOL 티켓",
    YES24: "YES24 티켓",
    TICKETLINK: "티켓링크"
};


// ========================================
// No.02 관리자 운영 현황 조회
// ========================================

export async function getAdminDashboard(config = {}) {

    const data = await fetchAdminDashboard(config);

    if (
        !data?.summary ||
        !Array.isArray(data.apiUsage)
    ) {
        throw new Error(
            "운영 현황 데이터 형식이 올바르지 않습니다."
        );
    }

    return {
        summary: data.summary,
        apiUsage: data.apiUsage
    };
}


// ========================================
// 수집 이력 데이터 변환
// ========================================

function normalizeCollectionLog(log) {

    const source =
        sourceLabels[log.sourceName] ??
        log.sourceName;

    return {

        id: log.collectionId,

        entryType: log.entryType,

        concertId:
            log.entryType === "CONCERT"
                ? log.concertId ?? null
                : null,

        concertTitle:
            log.concertTitle ?? null,

        collectionTarget:
            log.collectionTarget,

        parentCollectionId:
            log.parentCollectionId ?? null,

        executedAt:
            formatAdminDateTime(log.startedAt),

        endedAt:
            formatAdminDateTime(log.endedAt),

        source,

        runType: log.runType,

        status: log.result,

        collectedCount: log.collectedCount,

        createdCount: log.insertedCount,

        updatedCount: log.updatedCount,

        errorMessage:
            log.errorSummary ?? null
    };
}


// ========================================
// No.04 공연 수집 이력 조회
// ========================================

export async function getCollectionLogs(
    page = 1,
    limit = 20,
    config = {}
) {

    const data = await fetchCollectionLogs(
        page,
        limit,
        config
    );

    if (
        !Array.isArray(data?.items) ||
        typeof data.running !== "boolean"
    ) {
        throw new Error(
            "수집 이력 데이터 형식이 올바르지 않습니다."
        );
    }

    return {
        items: data.items.map(normalizeCollectionLog),
        hasMore: data.hasMore === true,
        running: data.running
    };
}


// ========================================
// No.13 최근 관리자 작업 이력 3건 조회
// ========================================

export async function getRecentActionLogs(
    config = {}
) {

    const data = await getAdminActionLogsPage(
        1,
        3,
        config
    );

    return data.items;
}


// ========================================
// No.03 수동 수집 실행
// ========================================

export async function executeManualCollection() {

    const data = await requestManualCollection(
        "ALL"
    );

    if (data?.accepted !== true) {
        throw new Error(
            "수집 요청이 접수되지 않았습니다."
        );
    }

    return data;
}
