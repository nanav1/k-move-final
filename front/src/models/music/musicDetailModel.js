import { getArtist, getAlbum, getSong } from "../../api/musicApi";


// ========================================
// SCR-003 아티스트 상세 조회
// ========================================

export async function getApiArtistDetail(artistId) {

    const response = await getArtist(artistId);

    if (!response.success || !response.data) {
        throw new Error(
            response.message ||
            "아티스트 조회에 실패했습니다."
        );
    }

    const data = response.data;

    const artist = {
        artistId: data.id,
        name: data.name,
        aliases: (data.aliases ?? []).map(alias => alias.name),
        country: data.country,
        startYear: data["life-span"]?.begin?.slice(0, 4),
        imageUrl: null
    };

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

    albums.sort((a, b) =>
        (b.releaseDate ?? "").localeCompare(a.releaseDate ?? "")
    );

    return {
        artist,
        albums
    };
}


// ========================================
// SCR-004 앨범 상세 조회
// ========================================

export async function getApiAlbumDetail(albumId) {

    const response = await getAlbum(albumId);

    if (!response.success || !response.data?.album) {
        throw new Error(
            response.message ||
            "앨범 조회에 실패했습니다."
        );
    }

    const data = response.data;
    const albumData = data.album;

    const artistCredit = albumData["artist-credit"]?.[0];

    const album = {
        albumId: albumData.id,
        title: albumData.title,
        artistId: artistCredit?.artist?.id ?? null,
        artistName: artistCredit?.name ?? "-",
        releaseDate: albumData["first-release-date"],
        type: albumData["primary-type"],
        imageUrl: null
    };

    const media = data.media ?? [];

    const tracks = [];

    for (let i = 0; i < media.length; i++) {

        const disc = media[i];

        const discTracks = disc.tracks ?? [];

        for (let j = 0; j < discTracks.length; j++) {

            const track = discTracks[j];

            const durationMs =
                track.length ?? track.recording?.length;

            tracks.push({
                trackId: track.id,
                discNumber: disc.position ?? i + 1,
                trackPosition: track.position ?? j + 1,
                trackNumber: track.number ?? track.position ?? j + 1,
                songId: track.recording?.id ?? null,
                title: track.title ?? track.recording?.title,
                duration: durationMs == null
                    ? null
                    : Math.floor(durationMs / 1000)
            });
        }
    }

    tracks.sort((a, b) =>
        a.discNumber - b.discNumber ||
        a.trackPosition - b.trackPosition
    );

    return {
        album,
        tracks
    };
}


// ========================================
// SCR-005 곡 상세 조회
// ========================================

export async function getApiSongDetail(songId) {

    // 백엔드 API 호출
    const response = await getSong(songId);

    // 응답 성공 여부 확인
    if (!response.success || !response.data?.song) {
        throw new Error(
            response.message ||
            "곡 조회에 실패했습니다."
        );
    }

    const data = response.data;
    const songData = data.song;

    // 아티스트 정보
    const artistCredit = songData["artist-credit"]?.[0];

    // 곡 기본 정보 변환
    const song = {
        songId: songData.id,
        title: songData.title,
        artistId: artistCredit?.artist?.id ?? null,
        artistName: artistCredit?.name
            ?? artistCredit?.artist?.name
            ?? "-",
        releaseDate: songData["first-release-date"] ?? null,
        duration: songData.length == null
            ? null
            : Math.floor(songData.length / 1000),
        imageUrl: null
    };

    // 수록 앨범 목록
    const releaseGroups = data.albums ?? [];

    const albums = [];

    // 중복 앨범 확인
    const albumIds = new Set();

    for (let i = 0; i < releaseGroups.length; i++) {

        const item = releaseGroups[i];

        // ID가 없거나 중복된 앨범 제외
        if (!item.id || albumIds.has(item.id)) {
            continue;
        }

        albumIds.add(item.id);

        albums.push({
            albumId: item.id,
            title: item.title,
            releaseDate: item["first-release-date"],
            type: item["primary-type"],
            imageUrl: null
        });
    }

    // 최초 발매일 내림차순 정렬
    albums.sort((a, b) =>
        (b.releaseDate ?? "").localeCompare(a.releaseDate ?? "")
    );

    // 곡 기본 정보 및 수록 앨범 반환
    return {
        song,
        albums
    };
}