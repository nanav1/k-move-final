
// 관리자 작업 이력 Model
// API 연동 전 검증용 Mock 데이터

const mockActionLogs = [
    {
        id: 1,
        executedAt: "12/15 11:30",
        adminId: 1,
        target: "공연 #12",
        action: "공연 등록"
    },
    {
        id: 2,
        executedAt: "12/15 11:20",
        adminId: 1,
        target: "공연 #35",
        action: "아티스트 연결"
    },
    {
        id: 3,
        executedAt: "12/15 11:10",
        adminId: 1,
        target: "공연 #5",
        action: "정보 수정"
    }
];


// 관리자 작업 이력 조회
export async function getAdminActionLogs() {

    return structuredClone(mockActionLogs);

}
