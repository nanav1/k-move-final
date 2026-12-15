<<<<<<< HEAD
// 개발용 화면 이동 기본 ID
=======
>>>>>>> main
export const devDefaultParams = {
    artistId: "df6c619f-4334-43e2-8b6a-4a32af1e4f85",
    albumId: "6ddc7e3d-6fc7-4859-9e35-b666e49b40f5",
    songId: "7c9374ac-0d6d-47c7-a7ee-544b5bd70475",
<<<<<<< HEAD
    concertId: "1",
    reviewId: "1"
=======
    concertId: "5",
    reviewId: "preview",
>>>>>>> main
};

// 개발 모드 화면 목록
export const devScreens = [
<<<<<<< HEAD
=======

>>>>>>> main
    // 공개 화면
    { id: "SCR-001", name: "메인 화면", path: "/", access: "PUBLIC" },
    { id: "SCR-002", name: "음악 정보 검색", path: "/search", access: "PUBLIC" },
    { id: "SCR-003", name: "아티스트 상세", path: "/artists/:artistId", access: "PUBLIC" },
    { id: "SCR-004", name: "앨범 상세", path: "/albums/:albumId", access: "PUBLIC" },
    { id: "SCR-005", name: "곡 상세", path: "/songs/:songId", access: "PUBLIC" },
    { id: "SCR-007", name: "공연 상세", path: "/concerts/:concertId", access: "PUBLIC" },
    { id: "SCR-010", name: "기록 상세", path: "/reviews/:reviewId", access: "PUBLIC" },
    { id: "SCR-014", name: "회원가입", path: "/signup", access: "PUBLIC" },
    { id: "SCR-015", name: "로그인", path: "/login", access: "PUBLIC" },
    { id: "SCR-024", name: "아티스트별 공연 목록", path: "/artists/:artistId/concerts", access: "PUBLIC" },
    { id: "SCR-025", name: "아티스트별 앨범 목록", path: "/artists/:artistId/albums", access: "PUBLIC" },

    // 회원 전용 화면
<<<<<<< HEAD
    { id: "SCR-008", name: "공연 후기 작성", path: "/reviews/concert/write", access: "USER" },
    { id: "SCR-008", name: "공연 후기 수정", path: "/reviews/concert/:reviewId/edit", access: "USER" },
    { id: "SCR-009", name: "음악 감상 작성", path: "/reviews/music/write", access: "USER" },
=======
    { id: "SCR-008", name: "공연 후기 작성", path: "/reviews/concert/write", query: { concertId: devDefaultParams.concertId, sessionId: "5" }, access: "USER" },
    { id: "SCR-008", name: "공연 후기 수정", path: "/reviews/concert/:reviewId/edit", access: "USER" },
    { id: "SCR-009", name: "앨범 감상 작성", path: "/reviews/music/write", query: { type: "album", id: devDefaultParams.albumId }, access: "USER" },
    { id: "SCR-009", name: "곡 감상 작성", path: "/reviews/music/write", query: { type: "song", id: devDefaultParams.songId }, access: "USER" },
>>>>>>> main
    { id: "SCR-009", name: "음악 감상 수정", path: "/reviews/music/:reviewId/edit", access: "USER" },
    { id: "SCR-011", name: "마이페이지", path: "/mypage", access: "USER" },
    { id: "SCR-016", name: "회원 정보 관리", path: "/mypage/settings", access: "USER" },

    // 관리자 전용 화면
    { id: "SCR-017", name: "관리자 대시보드", path: "/admin", access: "ADMIN" },
    { id: "SCR-018", name: "회원 관리", path: "/admin/users", access: "ADMIN" },
    { id: "SCR-019", name: "게시글 관리", path: "/admin/reviews", access: "ADMIN" },
    { id: "SCR-020", name: "공연 관리", path: "/admin/concerts", access: "ADMIN" },
    { id: "SCR-020", name: "공연 등록", path: "/admin/concerts/new", access: "ADMIN" },
<<<<<<< HEAD
    { id: "SCR-020", name: "공연 수정", path: "/admin/concerts/:concertId/edit", access: "ADMIN" }
=======
    { id: "SCR-020", name: "공연 수정", path: "/admin/concerts/:concertId/edit", access: "ADMIN" },
>>>>>>> main
];