
// SCR-017 관리자 대시보드 Model
// API 연동 전 화면 검증용 Mock 데이터

const mockDashboard = {

    // 서비스 운영 현황
    summary: {
        memberCount: 128,
        reviewCount: 246,
        concertCount: 32
    },


    // 당일 외부 API 호출 현황
    apiUsage: [
        {
            name: "MusicBrainz",
            successCount: 86,
            failureCount: 4
        },
        {
            name: "setlist.fm",
            successCount: 38,
            failureCount: 2
        }
    ],


    // 공연별 자동 수집 이력
    collectionLogs: [
        {
            id: 1,
            concertId: 5,
            concertTitle: "J-POP LIVE 2027",
            executedAt: "12/15 10:00",
            source: "멜론티켓",
            status: "SUCCESS",
            createdCount: 1,
            updatedCount: 0,
            errorMessage: null
        },
        {
            id: 2,
            concertId: 6,
            concertTitle: "ASIA TOUR 2027",
            executedAt: "12/15 10:01",
            source: "멜론티켓",
            status: "SUCCESS",
            createdCount: 0,
            updatedCount: 1,
            errorMessage: null
        },
        {
            id: 3,
            concertId: null,
            concertTitle: "SPECIAL LIVE",
            executedAt: "12/15 10:02",
            source: "멜론티켓",
            status: "FAILED",
            createdCount: 0,
            updatedCount: 0,
            errorMessage: "데이터 처리 오류"
        }
    ],


    // 관리자 작업 이력
    actionLogs: [
        {
            id: 1,
            executedAt: "12/15 11:30",
            adminId: 1,
            target: "회원 #12",
            action: "이용 정지"
        },
        {
            id: 2,
            executedAt: "12/15 11:20",
            adminId: 1,
            target: "게시글 #35",
            action: "게시글 삭제"
        },
        {
            id: 3,
            executedAt: "12/15 11:10",
            adminId: 1,
            target: "공연 #5",
            action: "정보 수정"
        }
    ]
};


// 관리자 대시보드 데이터 조회
export async function getAdminDashboard() {

    return structuredClone(mockDashboard);

}


// 수동 수집 실행 Mock
export async function executeManualCollection() {

    // 처리 중 상태 및 중복 실행 방지 테스트
    await new Promise(resolve =>
        setTimeout(resolve, 1000)
    );

    return {
        message: "Mock 테스트입니다. 실제 수집은 실행되지 않았습니다."
    };
}
