// ========================================
// SCR-002 음악 정보 검색
// ========================================


import {
    mockArtists,
    mockAlbums,
    mockSongs
} from "../../mocks/musicMock";


// 검색어 정규화
export function normalizeQuery(value) {
    return value.normalize("NFKC").trim().toLowerCase();
}


// 음악 정보 검색                   (검색 대상, 검색어)
export function searchMockMusic(type, query) {

    const keyword = normalizeQuery(query);

    if (!keyword) return [];
    // keyword 비워있으면 빈배열 반환
    let data;
    // 검색 대상에 해당하는 전체 가데이터를 담을 변수

    // 검색 대상 선택
    switch (type) {
        case "artist":
            data = mockArtists;
            break;

        case "album":
            data = mockAlbums;
            break;

        case "song":
            data = mockSongs;
            break;

        default:
            return [];
    }

    // 완전 일치 및 부분 일치
    const exactMatches = [];
    const partialMatches = [];

    for (let i = 0; i < data.length; i++) {

        const item = data[i];

        const names = [
            //왼쪽 값이 null 또는 undefined이면 오른쪽 값을 사용한다는 의미
            item.name ?? item.title,
            ...(item.aliases ?? [])
            //- 별칭이 있으면 → 별칭들을 하나씩 펼쳐서 나열
            //- 별칭이 없으면 → 빈 배열 [] 사용

        ].map(normalizeQuery);
        //some 배열 요소중 조건을 만족하는게 하나라도 있으면 true반환
        
        // 완전 일치하면 exactMatches 배열에 추가
        if (names.some(name => name === keyword)) {
            exactMatches.push(item);

        } else if (names.some(name => name.includes(keyword))) {
            partialMatches.push(item);
        }
    }
    return [...exactMatches, ...partialMatches];

}


// 가져온 데이터의 이름과 별칭을 검색어(keyword)와 비교해서,
// - 완전히 일치하면 → exactMatches.push(item)
// - 검색어가 포함되어 있으면 → partialMatches.push(item)
// - 둘 다 해당하지 않으면 → 저장하지 않음

