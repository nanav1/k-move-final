// 공연 상세 조회


// 공연 상세 조회
export async function getConcertDetail(_concertId) {

    // TODO: 공연 상세 API 연동
    return {
        pending: true,
        concert: null,
        tickets: [],
        sessions: [],
        setlist: [],
        reviews: [],
    };
}



// 회차별 세트리스트 조회


export function getSessionSetlist(setlist, sessionId) {

    const results = [];

    for (let i = 0; i < setlist.length; i++) {

        if (setlist[i].sessionId === sessionId) {
            results.push(setlist[i]);
        }
    }

    // 연주 순서 오름차순 정렬
    results.sort((a, b) => a.order - b.order);

    return results;
}



// 후기 작성 가능 회차 확인


export function canWriteReview(session) {

    return session?.confirmed === true &&
           session?.status === "ENDED";
}



// SCR-024 아티스트별 공연 목록 조회


export async function getArtistConcerts(artistId, type, page = 1) {

    // 공연 목록 API 연동 대기
    return {
        pending: true,
        concerts: [],
        hasMore: false
    };
}



// 공연 목록 정렬


export function sortConcerts(concerts, type) {

    const results = [...concerts];

    results.sort((a, b) => {

        const dateA = a.concertDate ?? "";
        const dateB = b.concertDate ?? "";

        // 날짜 미확인 공연은 마지막에 표시
        if (!dateA && !dateB) return 0;
        if (!dateA) return 1;
        if (!dateB) return -1;

        // 다가오는 공연: 오름차순
        if (type === "upcoming") {
            return dateA.localeCompare(dateB);
        }

        // 지난 공연: 내림차순
        return dateB.localeCompare(dateA);
    });

    return results;
}