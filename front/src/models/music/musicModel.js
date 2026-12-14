// ========================================
// SCR-002 음악 정보 검색
// ========================================

import { searchMusic } from "../../api/musicApi";


// 검색어 정규화
export function normalizeQuery(value) {
    return value.normalize("NFKC").trim().toLowerCase();
}


// ========================================
// 실제 백엔드 API 검색
// ========================================

export async function searchApiMusic(type, query) {

    const keyword = normalizeQuery(query);

    if (!keyword) return [];

    // 백엔드 API 호출
    const response = await searchMusic(type, keyword);

    // 응답 성공 여부 확인
    if (!response.success || !response.data) {
        throw new Error(
            response.message ||
            "음악 검색에 실패했습니다."
        );
    }

    const data = response.data;

    let items;

    // 검색 대상별 데이터 추출
    switch (type) {

        case "artist":
            items = data.artists ?? [];
            break;

        case "album":
            items = data["release-groups"] ?? [];
            break;

        case "song":
            items = data.recordings ?? [];
            break;

        default:
            return [];
    }

    // 화면 데이터 형식으로 변환
    const results = [];

    for (let i = 0; i < items.length; i++) {

        const item = convertSearchItem(type, items[i]);

        if (item !== null) {
            results.push(item);
        }
    }

    return sortSearchResults(results, keyword);
}


// ========================================
// 백엔드 데이터 변환
// ========================================

function convertSearchItem(type, item) {

    const artistCredit = item["artist-credit"]?.[0];

    switch (type) {

        case "artist":
            return {
                artistId: item.id,
                name: item.name,
                aliases: (item.aliases ?? []).map(alias => alias.name),
                country: item.country,
                startYear: item["life-span"]?.begin?.slice(0, 4),
                imageUrl: null
            };

        case "album":
            return {
                albumId: item.id,
                title: item.title,
                artistId: artistCredit?.artist?.id,
                artistName: artistCredit?.name,
                releaseDate: item["first-release-date"],
                type: item["primary-type"],
                imageUrl: null
            };

        case "song":
            return {
                songId: item.id,
                title: item.title,
                artistId: artistCredit?.artist?.id,
                artistName: artistCredit?.name,
                duration: item.length == null
                    ? null
                    : Math.floor(item.length / 1000)
            };

        default:
            return null;
    }
}


// ========================================
// 검색 결과 우선순위 정렬
// ========================================

function sortSearchResults(results, keyword) {

    const exactMatches = [];
    const partialMatches = [];
    const relatedMatches = [];

    for (let i = 0; i < results.length; i++) {

        const item = results[i];

        const names = [
            item.name ?? item.title ?? "",
            ...(item.aliases ?? [])
        ].map(normalizeQuery);

        // 완전 일치
        if (names.some(name => name === keyword)) {
            exactMatches.push(item);

            // 부분 일치
        } else if (names.some(name => name.includes(keyword))) {
            partialMatches.push(item);

            // 관련 검색 결과
        } else {
            relatedMatches.push(item);
        }
    }

    return [
        ...exactMatches,
        ...partialMatches,
        ...relatedMatches
    ];
}