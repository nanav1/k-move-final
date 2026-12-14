import api from "./client";

//--------------------------------------------------------------------

// 음악 정보 검색
export async function searchMusic(type, query) {

    const typeMap = {
        artist: "artist",
        album: "release-group",
        song: "recording"
    };

    const response = await api.get("/search", {
        params: {
            type: typeMap[type],
            query: query
        }
    });

    return response.data;
}   

//-----------------------------------------------------------------

// 아티스트 상세 조회
export async function getArtist(artistId) {
    const response = await api.get(`/artists/${artistId}`);
    return response.data;
}

// 아티스트 앨범 목록 조회
export async function getArtistAlbums(artistId) {
    const response = await api.get(`/artists/${artistId}/albums`);
    return response.data;
}


//------------------------------------------------------------------------

// 앨범 상세 조회
export async function getAlbum(albumId) {
    const response = await api.get(`/albums/${albumId}`);
    return response.data;
}

// 앨범 수록곡 조회
export async function getAlbumTracks(albumId) {
    const response = await api.get(`/albums/${albumId}/tracks`);
    return response.data;
}


//--------------------------------------------------------------------------

// 곡 상세 조회
export async function getSong(songId) {
    const response = await api.get(`/songs/${songId}`);
    return response.data;
}