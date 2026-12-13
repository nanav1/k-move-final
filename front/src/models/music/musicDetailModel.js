import {
    mockArtists,
    mockAlbums,
    mockConcerts
} from "../../mocks/musicMock";




// ========================================
// SCR-003 아티스트 상세 조회
// ========================================

export function getMockArtist(artistId) {

    for (let i = 0; i < mockArtists.length; i++) {

        if (mockArtists[i].artistId === artistId) {
            return mockArtists[i];
        }
    }

    return null;
}


// 아티스트별 앨범 조회
export function getMockArtistAlbums(artistId) {

    const albums = [];

    for (let i = 0; i < mockAlbums.length; i++) {

        if (mockAlbums[i].artistId === artistId) {
            albums.push(mockAlbums[i]);
        }
    }

    // 발매일 내림차순 정렬
    albums.sort((a, b) =>
        (b.releaseDate ?? "").localeCompare(a.releaseDate ?? "")
    );

    return albums;
}



// 다가오는 공연 조회
export function getMockUpcomingConcerts(artistId) {

    const concerts = [];

    // 현재 날짜 및 시간
    const now = new Date();

    for (let i = 0; i < mockConcerts.length; i++) {

        const concert = mockConcerts[i];

        // 아티스트 ID와 공연 날짜 비교
        if (
            concert.artistId === artistId &&
            new Date(concert.concertDate) >= now
        ) {
            concerts.push(concert);
        }
    }

    // 공연 개최일 오름차순 정렬
    concerts.sort((a, b) =>
        new Date(a.concertDate) - new Date(b.concertDate)
    );

    return concerts;
}


// 지난 공연 조회
export function getMockPastConcerts(artistId) {

    const concerts = [];

    const now = new Date();

    for (let i = 0; i < mockConcerts.length; i++) {

        const concert = mockConcerts[i];

        if (
            concert.artistId === artistId &&
            new Date(concert.concertDate) < now
        ) {
            concerts.push(concert);
        }
    }

    // 공연 개최일 내림차순 정렬
    concerts.sort((a, b) =>
        new Date(b.concertDate) - new Date(a.concertDate)
    );

    return concerts;
}