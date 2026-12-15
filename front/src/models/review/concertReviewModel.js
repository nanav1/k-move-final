import {
    getConcertDetail,
    getApiSessionSetlist,
    getSessionSetlist,
    canWriteReview,
} from "../concert/concertModel";



// 공연 후기 작성 대상 조회
export async function getConcertReviewTarget(concertId) {

    const result = await getConcertDetail(concertId);

    if (result.preview) {
        throw new Error(
            "실제 공연 정보를 선택해주세요."
        );
    }

    // 후기 작성 가능 회차 조회
    const sessions = result.sessions.filter(canWriteReview);

    // 회차별 세트리스트 조회
    const sessionSetlists = await Promise.all(
        sessions.map((session) =>
            getApiSessionSetlist(
                concertId,
                session.sessionId
            )
        )
    );

    const setlist = sessionSetlists.flat();

    // 세트리스트 곡 식별자 검증
    const hasInvalidTrack = setlist.some(
        (song) => song.setlistTrackId == null
    );

    if (hasInvalidTrack) {
        throw new Error(
            "세트리스트 곡 식별자 정보가 누락되었습니다."
        );
    }

    return {
        ...result,
        sessions,
        setlist,
    };
}


// 해당 공연 회차의 곡별 감상 존재 여부 확인
export function hasSessionTrackReview(content, sessionId) {

    if (!content) return false;

    if (
        content.type === "trackReview" &&
        content.attrs?.sourceType === "CONCERT" &&
        String(content.attrs?.sourceId) === String(sessionId)
    ) {
        return true;
    }

    return (content.content ?? []).some((node) =>
        hasSessionTrackReview(node, sessionId)
    );
}


// 선택한 회차의 세트리스트 변환


export function createTrackGroups(
    sessions,
    setlist,
    selectedSessionIds
) {

    return sessions
        .filter((session) =>
            selectedSessionIds.includes(
                String(session.sessionId)
            )
        )
        .map((session) => {

            const date =
                session.concertDate?.slice(0, 10);

            const songs = getSessionSetlist(
                setlist,
                session.sessionId
            );

            return {
                id: String(session.sessionId),

                label:
                    `${date} · ${session.sessionNumber}회차`,

                tracks: songs.map((song) => ({
                    sourceType: "CONCERT",

                    sourceId: String(session.sessionId),

                    sourceItemId: String(song.setlistTrackId),

                    recordingMbid:
                        song.recordingMbid ?? song.songId ?? null,

                    trackNumber: song.order,
                    songTitle: song.title,
                    concertDate: date,
                })),
            };
        });
}