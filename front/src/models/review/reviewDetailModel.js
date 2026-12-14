import { getReviewDetail } from "../../api/reviewApi";



// 기록 유형


export const REVIEW_TYPES = {
    CONCERT: "CONCERT",
    ALBUM: "ALBUM",
    SONG: "SONG",
};



// 기록 유형별 표시 명칭


export function getReviewTypeLabel(type) {

    switch (type) {

        case REVIEW_TYPES.CONCERT:
            return "공연 후기";

        case REVIEW_TYPES.ALBUM:
            return "앨범 감상";

        case REVIEW_TYPES.SONG:
            return "곡 감상";

        default:
            return "감상 기록";
    }
}



// Tiptap 본문 데이터 변환


export function parseReviewContent(content) {

    if (!content) {
        return {
            type: "doc",
            content: [
                {
                    type: "paragraph",
                },
            ],
        };
    }

    const parsed = typeof content === "string"
        ? JSON.parse(content)
        : content;

    if (
        parsed?.type !== "doc" ||
        !Array.isArray(parsed.content)
    ) {
        throw new Error(
            "본문 데이터 형식이 올바르지 않습니다."
        );
    }

    return parsed;
}



// 기록 상세 정보 조회


export async function getReviewDetailData(reviewId) {
    
    // 개발 환경 화면 테스트용
if (import.meta.env.DEV && reviewId === "preview") {

    return {
        review: {
            reviewId: "preview",
            type: "CONCERT",
            title: "잊을 수 없는 이틀간의 공연",
            nickname: "나브",
            profileImageUrl: null,
            createdAt: "2026-12-14T15:30:00",
            updatedAt: null,
            isPublic: true,
            isMine: true,
            isLiked: true,
            likeCount: 12,
            commentCount: 2,

            content: {
                type: "doc",
                content: [
                    {
                        type: "paragraph",
                        content: [
                            {
                                type: "text",
                                text: "정말 기다렸던 공연이었다.",
                            },
                        ],
                    },
                    {
                        type: "paragraph",
                        content: [
                            {
                                type: "text",
                                marks: [
                                    { type: "bold" },
                                    {
                                        type: "textStyle",
                                        attrs: {
                                            color: "#2563eb",
                                            fontSize: "18pt",
                                        },
                                    },
                                ],
                                text: "最高のライブでした！",
                            },
                        ],
                    },
                    {
                        type: "paragraph",
                        attrs: {
                            textAlign: "center",
                        },
                        content: [
                            {
                                type: "text",
                                text: "가운데 정렬 테스트",
                            },
                        ],
                    },
                    {
                        type: "image",
                        attrs: {
                            src: "/review-preview.jpg",
                            width: 400,
                            height: null,
                        },
                    },
                    {
                        type: "trackReview",
                        attrs: {
                            blockId: "CONCERT:1:1",
                            sourceType: "CONCERT",
                            sourceId: "1",
                            sourceItemId: "1",
                            recordingMbid: null,
                            trackNumber: 1,
                            songTitle: "夜に駆ける",
                            concertDate: "2024-12-07",
                        },
                        content: [
                            {
                                type: "paragraph",
                                content: [
                                    {
                                        type: "text",
                                        text: "첫 곡부터 정말 좋았다.",
                                    },
                                ],
                            },
                        ],
                    },
                    {
                        type: "trackReview",
                        attrs: {
                            blockId: "CONCERT:2:1",
                            sourceType: "CONCERT",
                            sourceId: "2",
                            sourceItemId: "1",
                            recordingMbid: null,
                            trackNumber: 1,
                            songTitle: "群青",
                            concertDate: "2024-12-08",
                        },
                        content: [
                            {
                                type: "paragraph",
                                content: [
                                    {
                                        type: "text",
                                        text: "다시 듣고 싶은 무대.",
                                    },
                                ],
                            },
                        ],
                    },
                    {
                        type: "paragraph",
                        content: [
                            {
                                type: "text",
                                text: "다음 공연에도 꼭 가고 싶다.",
                            },
                        ],
                    },
                ],
            },
        },

        concert: {
            concertId: "preview",
            title: "YOASOBI ASIA TOUR 2024-2025",
            artistName: "YOASOBI",
            artistId: null,
            concertDate: "2024-12-07T18:00:00",
            venue: "인스파이어 아레나",
            status: "ENDED",
            imageUrl: null,
        },

        album: null,
        song: null,

        sessions: [
            {
                sessionId: 1,
                sessionNumber: 1,
                concertDate: "2024-12-07T18:00:00",
            },
            {
                sessionId: 2,
                sessionNumber: 2,
                concertDate: "2024-12-08T18:00:00",
            },
        ],

        comments: [
            {
                commentId: 1,
                nickname: "테스트 회원 1",
                profileImageUrl: null,
                content: "저도 이 공연에 다녀왔어요!",
                createdAt: "2026-12-14T16:00:00",
                isMine: false,
            },
            {
                commentId: 2,
                nickname: "테스트 회원 2",
                profileImageUrl: null,
                content: "후기 잘 읽었습니다.\n다음 공연도 기대되네요.",
                createdAt: "2026-12-14T17:00:00",
                isMine: false,
            },
        ],
    };
}


    if (!reviewId) {
        throw new Error(
            "기록 정보가 지정되지 않았습니다."
        );
    }

    const response = await getReviewDetail(reviewId);

    if (!response.success || !response.data?.review) {
        throw new Error(
            response.message ||
            "기록 정보를 조회하지 못했습니다."
        );
    }

    const data = response.data;

    const review = {
        ...data.review,
        content: parseReviewContent(
            data.review.content
        ),
    };

    if (!Object.values(REVIEW_TYPES).includes(review.type)) {
        throw new Error(
            "올바르지 않은 기록 유형입니다."
        );
    }

    return {
        review,

        // 기록 대상 정보
        concert: data.concert ?? null,
        album: data.album ?? null,
        song: data.song ?? null,

        // 관람 회차
        sessions: (data.allSessions ?? data.sessions ?? []).map(
            (session) => ({
                ...session,
                attended: (data.sessions ?? []).some(
                    (attendedSession) =>
                        String(attendedSession.sessionId) ===
                        String(session.sessionId)
                ),
            })
        ),

        // 댓글
        comments: data.comments ?? [],
    };
}



// 기록 수정 화면 경로 생성


export function getReviewEditPath(review) {

    if (!review?.reviewId) return null;

    switch (review.type) {

        case REVIEW_TYPES.CONCERT:

            return `/reviews/concert/${review.reviewId}/edit`;

        case REVIEW_TYPES.ALBUM:
        case REVIEW_TYPES.SONG:

            return `/reviews/music/${review.reviewId}/edit`;

        default:

            return null;
    }
}


// 기록 수정 데이터 조회

export async function getReviewEditData(reviewId, allowedTypes) {

    const data = await getReviewDetailData(reviewId);

    if (data.review.isMine !== true) {
        throw new Error("기록을 수정할 권한이 없습니다.");
    }

    if (!allowedTypes.includes(data.review.type)) {
        throw new Error("올바르지 않은 기록 유형입니다.");
    }

    return data;
}