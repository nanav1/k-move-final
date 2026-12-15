import { searchMusic } from "../../api/musicApi";

import {
    addFavorite,
    removeFavorite
} from "../../api/memberApi";

// 검색어 정규화
export function normalizeQuery(value) {
    return value.normalize("NFKC").trim().toLowerCase();
}

// SCR-002 음악 정보 검색
export async function searchApiMusic(type, query) {

    const keyword = normalizeQuery(query);

    if (!keyword) return [];

    // 백엔드 API 호출
    const response = await searchMusic(type, keyword);

    // 응답 실패 처리
    if (!response.success) {
        throw new Error(
            response.message ||
            "음악 검색에 실패했습니다."
        );
    }

    // 응답 데이터 구조 확인
    if (!Array.isArray(response.data?.items)) {
        throw new Error(
            "검색 결과 형식이 올바르지 않습니다."
        );
    }

    // 검색 결과 반환
    return response.data.items;
}

// ========================================
// SCR-002 / SCR-003 즐겨찾기 등록 및 해제
// ========================================

export async function toggleArtistFavorite(
    artistId,
    isFavorite
) {

    const response = isFavorite
        ? await removeFavorite(artistId)
        : await addFavorite(artistId);

    // 응답 실패 처리
    if (!response.success) {
        throw new Error(
            response.message ||
            "즐겨찾기 변경에 실패했습니다."
        );
    }

    // 변경된 즐겨찾기 상태 반환
    return !isFavorite;
}