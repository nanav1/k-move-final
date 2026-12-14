import { getArtist } from "../../api/musicApi";

import {
    mockAlbums,
    mockSongs,
    mockTracks
} from "../../mocks/musicMock";


// ========================================
// SCR-003 실제 아티스트 상세 조회
// ========================================

export async function getApiArtistDetail(artistId) {

    // 백엔드 API 호출
    const response = await getArtist(artistId);

    // 응답 성공 여부 확인
    if (!response.success || !response.data) {
        throw new Error("아티스트 조회에 실패했습니다.");
    }

    const data = response.data;

    // 아티스트 기본 정보 변환
    const artist = {
        artistId: data.id,
        name: data.name,
        aliases: (data.aliases ?? []).map(alias => alias.name),
        country: data.country,
        startYear: data["life-span"]?.begin?.slice(0, 4),
        imageUrl: null
    };

    // 아티스트별 앨범 목록
    const releaseGroups = data["release-groups"] ?? [];

    const albums = [];

    for (let i = 0; i < releaseGroups.length; i++) {

        const item = releaseGroups[i];

        albums.push({
            albumId: item.id,
            title: item.title,
            artistId: artist.artistId,
            artistName: artist.name,
            releaseDate: item["first-release-date"],
            type: item["primary-type"],
            imageUrl: null
        });
    }

    // 최초 발매일 내림차순 정렬
    albums.sort((a, b) =>
        (b.releaseDate ?? "").localeCompare(a.releaseDate ?? "")
    );

    // 아티스트 정보 및 앨범 목록 반환
    return {
        artist,
        albums
    };
}


// ========================================
// SCR-004 기존 앨범 상세 조회
// API 전환 후 제거 예정
// ========================================

// 앨범 기본 정보 조회
export function getMockAlbum(albumId) {

    for (let i = 0; i < mockAlbums.length; i++) {

        if (mockAlbums[i].albumId === albumId) {
            return mockAlbums[i];
        }
    }

    return null;
}


// 앨범별 수록곡 조회
export function getMockAlbumTracks(albumId) {

    const tracks = [];

    for (let i = 0; i < mockTracks.length; i++) {

        const track = mockTracks[i];

        if (track.albumId === albumId) {

            for (let j = 0; j < mockSongs.length; j++) {

                const song = mockSongs[j];

                if (song.songId === track.songId) {

                    tracks.push({
                        trackNumber: track.trackNumber,
                        songId: song.songId,
                        title: song.title,
                        duration: song.duration
                    });

                    break;
                }
            }
        }
    }

    // 트랙 번호 오름차순 정렬
    tracks.sort((a, b) => a.trackNumber - b.trackNumber);

    return tracks;
}