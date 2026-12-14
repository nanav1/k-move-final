// SCR-008 공연 후기 작성·수정 화면

import ReviewEditor from "../../components/review/ReviewEditor";

// 개발 및 테스트용 데이터
const mockSessions = [
    {
        id: "101",
        date: "2024-12-07",
        songs: ["夜に駆ける", "怪物", "群青"],
    },
    {
        id: "102",
        date: "2024-12-08",
        songs: ["夜に駆ける", "アイドル", "群青"],
    },
];

const trackGroups = mockSessions.map((session) => ({
    id: session.id,
    label: session.date,

    tracks: session.songs.map((songTitle, index) => ({
        sourceType: "CONCERT",
        sourceId: session.id,
        sourceItemId: String(index + 1),
        recordingMbid: null,
        trackNumber: index + 1,
        songTitle,
        concertDate: session.date,
    })),
}));

export default function ConcertReviewEditor() {
    return (
        <main
            style={{
                maxWidth: "1200px",
                margin: "40px auto",
                padding: "0 20px",
            }}
        >
            <h2>YOASOBI ASIA TOUR 2024-2025</h2>

            <input
                type="text"
                placeholder="후기 제목을 입력하세요."
                style={{
                    width: "100%",
                    padding: "12px",
                    marginBottom: "20px",
                    boxSizing: "border-box",
                }}
            />

            <ReviewEditor
                trackGroups={trackGroups}
                onChange={(content) => {
                    console.log("본문 JSON:", content);
                }}
            />
        </main>
    );
}