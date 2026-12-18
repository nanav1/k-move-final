import {
    getArchiveStats,
    getArchiveUpcoming,
    getArchiveRecords,
} from "../../api/archiveApi";


// 기록 유형
export const ARCHIVE_TYPES = {
    ALL: "ALL",
    CONCERT: "CONCERT",
    ALBUM: "ALBUM",
    SONG: "SONG",
};


// 기본 검색 조건
export const DEFAULT_ARCHIVE_FILTER = {
    type: "ALL",
    keyword: "",
    isPublic: "",
    fromDate: "",
    toDate: "",
    sort: "LATEST",
};


// 공통 응답 검증
function validateResponse(response, message) {

    if (!response?.success || !response.data) {
        throw new Error(
            response?.message || message
        );
    }

    return response.data;
}


// 개인 활동 통계 조회
export async function getArchiveStatsData() {

    const response = await getArchiveStats();

    return validateResponse(
        response,
        "활동 통계를 조회하지 못했습니다."
    );
}


// 예정 공연 및 예매 조회
export async function getArchiveUpcomingData() {

    const response = await getArchiveUpcoming();

    return validateResponse(
        response,
        "예정 일정을 조회하지 못했습니다."
    );
}


// 개인 기록 검색 조건 생성
function createRecordParams(filter) {

    const {
        type,
        keyword,
        isPublic,
        fromDate,
        toDate,
        sort,
    } = filter;

    const params = {
        type,
        sort,
    };

    if (keyword?.trim()) {
        params.keyword = keyword.trim();
    }

    if (
        isPublic !== "" &&
        isPublic !== undefined &&
        isPublic !== null
    ) {
        params.isPublic =
            isPublic === true || isPublic === "true";
    }

    // 공연 기록에만 관람 날짜 조건 적용
    if (type === ARCHIVE_TYPES.CONCERT) {

        if (fromDate && toDate && fromDate > toDate) {
            throw new Error(
                "시작 날짜는 종료 날짜보다 늦을 수 없습니다."
            );
        }

        if (fromDate) {
            params.fromDate = fromDate;
        }

        if (toDate) {
            params.toDate = toDate;
        }

    } else if (sort.startsWith("ATTENDED_")) {

        params.sort = "LATEST";
    }

    return params;
}


// 개인 기록 목록 조회
export async function getArchiveRecordsData(
    filter = DEFAULT_ARCHIVE_FILTER
) {

    const params = createRecordParams(filter);

    const response = await getArchiveRecords(params);

    return validateResponse(
        response,
        "기록 목록을 조회하지 못했습니다."
    );
}


// 기록 유형별 표시 명칭
export function getArchiveTypeLabel(type) {

    switch (type) {

        case ARCHIVE_TYPES.CONCERT:
            return "공연 후기";

        case ARCHIVE_TYPES.ALBUM:
            return "앨범 감상";

        case ARCHIVE_TYPES.SONG:
            return "곡 감상";

        default:
            return "전체 기록";
    }
}