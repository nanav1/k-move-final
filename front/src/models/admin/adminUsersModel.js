
// SCR-018 관리자 회원 관리 Model
// API 연동 전 검증용 Mock 데이터

let mockMembers = [
    {
        id: 1,
        email: "user1@example.com",
        nickname: "musicfan",
        createdAt: "2026.12.08",
        status: "ACTIVE"
    },
    {
        id: 2,
        email: "user2@example.com",
        nickname: "jpopfan",
        createdAt: "2026.12.10",
        status: "SUSPENDED"
    },
    {
        id: 3,
        email: "user3@example.com",
        nickname: "listener",
        createdAt: "2026.12.12",
        status: "ACTIVE"
    }
];


// 회원 목록 조회 및 검색
export async function getAdminMembers(keyword = "") {

    const search = keyword.trim().toLowerCase();

    const members = mockMembers.filter(member =>
        member.email.toLowerCase().includes(search) ||
        member.nickname.toLowerCase().includes(search)
    );

    return structuredClone(members);
}


// 회원 이용 상태 변경
export async function updateMemberStatus(memberId, status) {

    if (!["ACTIVE", "SUSPENDED"].includes(status)) {
        throw new Error("잘못된 회원 상태입니다.");
    }

    const member = mockMembers.find(
        member => member.id === memberId
    );

    if (!member) {
        throw new Error("존재하지 않는 회원입니다.");
    }

    mockMembers = mockMembers.map(member =>
        member.id === memberId
            ? { ...member, status }
            : member
    );

    return {
        memberId,
        status
    };
}
