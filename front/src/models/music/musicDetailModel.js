import {
    getArtist,
    getAlbum,
    getSong,
    getArtistAlbums
} from "../../api/musicApi";

import {
    getArtistInfo,
    getArtistRecentAlbums
} from "../../api/musicApi";

import {
    getAlbumReviews,
    getSongReviews
} from "../../api/reviewApi";

// ========================================
// SCR-003 아티스트 상세 조회
// ========================================

export async function getApiArtistDetail(artistId) {

    const response = await getArtist(artistId);

    // 응답 실패 처리
    if (!response.success) {
        throw new Error(
            response.message ||
            "아티스트 조회에 실패했습니다."
        );
    }

    // 응답 데이터 구조 확인
    const data = response.data;

    if (!data?.artist ||
        !Array.isArray(data.recentAlbums)) {
        throw new Error(
            "아티스트 정보 형식이 올바르지 않습니다."
        );
    }

    return {
        artist: data.artist,
        albums: data.recentAlbums
    };
}

// ========================================
// SCR-004 앨범 상세 조회
// ========================================

export async function getApiAlbumDetail(albumId) {

    const response = await getAlbum(albumId);

    // 응답 실패 처리
    if (!response.success) {
        throw new Error(
            response.message ||
            "앨범 조회에 실패했습니다."
        );
    }

    // 응답 데이터 구조 확인
    const data = response.data;

    if (!data?.album ||
        !Array.isArray(data.tracks)) {
        throw new Error(
            "앨범 정보 형식이 올바르지 않습니다."
        );
    }

    return {
        album: data.album,
        tracks: data.tracks
    };
}
// ========================================
// SCR-005 곡 상세 조회
// ========================================

export async function getApiSongDetail(songId) {

    const response = await getSong(songId);

    // 응답 실패 처리
    if (!response.success) {
        throw new Error(
            response.message ||
            "곡 조회에 실패했습니다."
        );
    }

    // 응답 데이터 구조 확인
    const data = response.data;

    if (!data?.song ||
        !Array.isArray(data.albums)) {
        throw new Error(
            "곡 정보 형식이 올바르지 않습니다."
        );
    }

    return {
        song: data.song,
        albums: data.albums
    };
}


// ========================================
// SCR-025 아티스트별 앨범 목록 조회
// ========================================

export async function getApiArtistAlbums(
    artistId,
    type = "all",
    offset = 0,
    limit = 20
) {

    const response = await getArtistAlbums(
        artistId,
        type,
        offset,
        limit
    );

    // 응답 실패 처리
    if (!response.success) {
        throw new Error(
            response.message ||
            "앨범 목록 조회에 실패했습니다."
        );
    }

    // 응답 데이터 구조 확인
    const data = response.data;

    if (!data ||
        typeof data.artistId !== "string" ||
        typeof data.artistName !== "string" ||
        !Array.isArray(data.albums) ||
        typeof data.hasMore !== "boolean") {
        throw new Error(
            "앨범 목록 형식이 올바르지 않습니다."
        );
    }

    return {
        artist: {
            artistId: data.artistId,
            name: data.artistName,
            imageUrl: data.imageUrl
        },
        albums: data.albums,
        hasMore: data.hasMore
    };
}


// ========================================
// SCR-004 앨범 감상 조회
// ========================================

export async function getApiAlbumReviews(albumId, scope) {

    const response = await getAlbumReviews(albumId, scope);

    if (!response.success) {
        throw new Error(
            response.message ||
            "앨범 감상 조회에 실패했습니다."
        );
    }

    if (!Array.isArray(response.data?.items)) {
        throw new Error(
            "앨범 감상 정보 형식이 올바르지 않습니다."
        );
    }

    return response.data.items;
}


// ========================================
// SCR-005 곡 감상 조회
// ========================================

export async function getApiSongReviews(songId, scope) {

    const response = await getSongReviews(songId, scope);

    if (!response.success) {
        throw new Error(
            response.message ||
            "곡 감상 조회에 실패했습니다."
        );
    }

    if (!Array.isArray(response.data?.items)) {
        throw new Error(
            "곡 감상 정보 형식이 올바르지 않습니다."
        );
    }

    return response.data.items;
}

// 아티스트 기본 정보 조회
export async function getApiArtistInfo(artistId) {

    const response = await getArtistInfo(artistId);

    if (!response.success || !response.data?.artistId) {
        throw new Error(
            response.message ||
            "아티스트 정보 조회에 실패했습니다."
        );
    }

    return response.data;
}

// 아티스트 최근 발매 앨범 조회
export async function getApiArtistRecentAlbums(artistId) {

    const response = await getArtistRecentAlbums(artistId);

    if (!response.success || !Array.isArray(response.data)) {
        throw new Error(
            response.message ||
            "최근 앨범 조회에 실패했습니다."
        );
    }

    return response.data;
}