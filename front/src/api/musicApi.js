
import api from "./client";


// 검색 대상 변환
const typeMap = {
    artist: "artist",
    album: "release-group",
    song: "recording"
};


// ========================================
// 음악 정보 검색 (SCR-002)
// ========================================

export async function searchMusic(
    type,
    query,
    config = {}
) {

    const response = await api.get("/search", {
        ...config,
        params: {
            type: typeMap[type],
            query: query
        }
    });

    return response.data;
}


// ========================================
// 음악 상세 정보 공통 조회
// ========================================

export async function getMusicDetail(type, mbid) {

    const response = await api.get("/detail", {
        params: {
            type: typeMap[type],
            mbid: mbid
        }
    });

    return response.data;
}


// ========================================
// 아티스트 상세 조회 (SCR-003)
// ========================================

export async function getArtist(artistId) {

    return getMusicDetail("artist", artistId);
}


// ========================================
// 아티스트 앨범 목록 조회 (SCR-025)
// ========================================

export async function getArtistAlbums(
    artistId,
    type = "all",
    offset = 0,
    limit = 20
) {

    const response = await api.get(
        `/artists/${artistId}/albums`,
        {
            params: {
                type,
                offset,
                limit
            }
        }
    );

    return response.data;
}


// ========================================
// 앨범 상세 조회 (SCR-004)
// ========================================

export async function getAlbum(albumId) {

    return getMusicDetail("album", albumId);
}


// ========================================
// 앨범 수록곡 조회
// ========================================

export async function getAlbumTracks(albumId) {

    const response = await api.get(
        `/albums/${albumId}/tracks`
    );

    return response.data;
}


// ========================================
// 곡 상세 조회 (SCR-005)
// ========================================

export async function getSong(songId) {

    return getMusicDetail("song", songId);
}


// ========================================
// 아티스트 기본 정보 독립 조회
// ========================================

export async function getArtistInfo(
    artistId,
    config = {}
) {

    const response = await api.get(
        `/artists/${artistId}`,
        config
    );

    return response.data;
}


// ========================================
// 아티스트 최근 발매 앨범 독립 조회
// ========================================

export async function getArtistRecentAlbums(artistId) {

    const response = await api.get(
        `/artists/${artistId}/albums/recent`
    );

    return response.data;
}


// ========================================
// 음악 이미지 조회
// ========================================

export async function getMusicImage(type, mbid) {

    const response = await api.get(
        "/music/image",
        {
            params: {
                type,
                mbid
            }
        }
    );

    return response.data;
}