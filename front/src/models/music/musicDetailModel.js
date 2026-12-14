import { getArtist, getAlbum } from "../../api/musicApi";


// ========================================
// SCR-003 아티스트 상세 조회
// ========================================

export async function getApiArtistDetail(artistId) {

    const response = await getArtist(artistId);

    if (!response.success || !response.data) {
        throw new Error("아티스트 조회에 실패했습니다.");
    }

    const data = response.data;

    // 아티스트 기본 정보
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
        throw new Error("앨범 조회에 실패했습니다.");
    }

    const data = response.data;
    const albumData = data.album;

    // 아티스트 정보
    const artistCredit = albumData["artist-credit"]?.[0];

    // 앨범 기본 정보
    const album = {
        albumId: albumData.id,
        title: albumData.title,
        artistId: artistCredit?.artist?.id ?? null,
        artistName: artistCredit?.name ?? "-",
        releaseDate: albumData["first-release-date"],
        type: albumData["primary-type"],
        imageUrl: null
    };

    // 대표 발매판의 디스크 목록
    const media = data.media ?? [];

    const tracks = [];

    // 디스크별 수록곡 조회
    for (let i = 0; i < media.length; i++) {

        const disc = media[i];

        const discTracks = disc.tracks ?? [];

        for (let j = 0; j < discTracks.length; j++) {

            const track = discTracks[j];

            // 재생 시간 (밀리초)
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

    // 디스크 번호 및 수록 순서 정렬
    tracks.sort((a, b) =>
        a.discNumber - b.discNumber ||
        a.trackPosition - b.trackPosition
    );

    return {
        album,
        tracks
    };
}