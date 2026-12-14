// 곡별 감상 식별자 생성
export function getTrackReviewBlockId(track) {

    if (
        !track ||
        !["CONCERT", "ALBUM"].includes(track.sourceType) ||
        track.sourceId == null ||
        track.sourceItemId == null ||
        !String(track.sourceId).trim() ||
        !String(track.sourceItemId).trim()
    ) {
        return null;
    }

    return [
        track.sourceType,
        track.sourceId,
        track.sourceItemId,
    ].map(encodeURIComponent).join(":");
}

// 본문 내 곡별 감상 블록 조회
export function getTrackReviewNodes(content) {

    if (!content) return [];

    const tracks = [];

    if (content.type === "trackReview") {
        tracks.push(content);
    }

    for (const child of content.content ?? []) {
        tracks.push(...getTrackReviewNodes(child));
    }

    return tracks;
}