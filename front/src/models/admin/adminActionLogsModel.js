
import {
    getAdminActionLogs as fetchAdminActionLogs
} from "../../api/adminApi";


// ========================================
// 관리자 화면 공통 일시 변환 (KST)
// ========================================

export function formatAdminDateTime(value) {

    if (!value) return "-";

    const date = new Date(value);

    if (Number.isNaN(date.getTime())) {
        return "-";
    }

    return new Intl.DateTimeFormat("ko-KR", {
        timeZone: "Asia/Seoul",
        year: "numeric",
        month: "2-digit",
        day: "2-digit",
        hour: "2-digit",
        minute: "2-digit",
        hourCycle: "h23"
    }).format(date);
}


// ========================================
// 관리자 작업 이력 데이터 변환
// ========================================

function normalizeActionLog(log) {

    const targetLabels = {
        CONCERT: "공연",
        COLLECTION: "수집"
    };

    const targetType =
        targetLabels[log.targetType] ??
        log.targetType;

    return {
        id: log.actionId,

        executedAt:
            formatAdminDateTime(log.createdAt),

        adminId:
            log.adminId ?? "삭제된 관리자",

        target:
            `${targetType} #${log.targetId}`,

        action:
            log.actionSummary
    };
}


// ========================================
// No.13 관리자 작업 이력 페이지 조회
// ========================================

export async function getAdminActionLogsPage(
    page = 1,
    limit = 20,
    config = {}
) {

    const data = await fetchAdminActionLogs(
        page,
        limit,
        config
    );

    if (!Array.isArray(data?.items)) {
        throw new Error(
            "관리자 작업 이력 데이터 형식이 올바르지 않습니다."
        );
    }

    return {
        items: data.items.map(normalizeActionLog),
        hasMore: data.hasMore === true
    };
}


// ========================================
// 기존 작업 이력 Controller 호환
// ========================================

export async function getAdminActionLogs() {

    const data = await getAdminActionLogsPage();

    return data.items;
}
