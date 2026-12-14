import {
    getApiAlbumDetail,
    getApiSongDetail,
} from "../music/musicDetailModel";



// 감상 작성 대상 조회


export async function getMusicReviewTarget(type, id) {

    if (!id) {
        throw new Error("감상 대상이 지정되지 않았습니다.");
    }

    if (type === "album") {
        return getApiAlbumDetail(id);
    }

    if (type === "song") {
        return getApiSongDetail(id);
    }

    throw new Error("올바르지 않은 감상 유형입니다.");
}



// 앨범 수록곡을 감상 편집기 형식으로 변환


export function createAlbumTrackGroups(albumId, tracks) {

    const groups = new Map();

    const sortedTracks = [...tracks].sort((a, b) =>
        (a.discNo ?? 1) - (b.discNo ?? 1) ||
        a.trackPosition - b.trackPosition
    );

    for (const track of sortedTracks) {

        const discNo = track.discNo ?? 1;

        if (!groups.has(discNo)) {
            groups.set(discNo, {
                id: `disc-${discNo}`,
                label: `DISC ${discNo}`,
                tracks: [],
            });
        }

        groups.get(discNo).tracks.push({
            sourceType: "ALBUM",
            sourceId: String(albumId),

            sourceItemId: String(
                track.trackId ??
                `${discNo}-${track.trackPosition}`
            ),

            recordingMbid: track.songId ?? null,
            trackNumber: track.trackNumber,
            songTitle: track.title,
            concertDate: null,
        });
    }

    return [...groups.values()];
}