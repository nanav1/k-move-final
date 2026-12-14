import {
    getConcertDetail,
    getSessionSetlist,
    canWriteReview,
} from "../concert/concertModel";


// ========================================
// 공연 후기 작성 대상 조회
// ========================================

export async function getConcertReviewTarget(concertId) {

    const result = await getConcertDetail(concertId);

    return {
        ...result,

        // 종료 및 확정된 공연 회차만 선택 가능
        sessions: result.sessions.filter(canWriteReview),
    };
}


// ========================================
// 선택한 회차의 세트리스트 변환
// ========================================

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
                    sourceItemId: String(song.order),

                    recordingMbid:
                        song.recordingMbid ?? null,

                    trackNumber: song.order,
                    songTitle: song.title,
                    concertDate: date,
                })),
            };
        });
}