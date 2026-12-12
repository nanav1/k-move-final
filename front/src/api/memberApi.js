import api from "./client";

// ---------------------------------------------------------------------

// 회원가입
export async function signup(data) {

    const response = await api.post("/auth/signup", data, {
        timeout: 10000
    });

    return response.data;
}

// 이메일 인증번호 검증 및 자동 로그인
export async function verifyEmail(code) {

    const response = await api.post("/auth/verify-email", {
        code
    });

    return response.data;
}

// 이메일 인증 대기 상태 조회
export async function getVerificationStatus() {

    const response = await api.get(
        "/auth/verification-status"
    );

    return response.data;
}

// 이메일 인증번호 재발송
export async function resendVerification() {

    const response = await api.post(
        "/auth/resend-verification",
        null,
        { timeout: 10000 }
    );

    return response.data;
}

export async function completeSignup() {

    const response = await api.post("/auth/signup/complete");

    return response.data;
}


// 로그인
export async function login(data) {

    const params = new URLSearchParams();

    params.append("email", data.email);
    params.append("password", data.password);

    const response = await api.post("/auth/login", params, {
        headers: {
            "Content-Type": "application/x-www-form-urlencoded"
        }
    });

    return response.data;
}

// 로그아웃
export async function logout() {

    await api.post("/auth/logout");

    return {
        success: true
    };
}

// ------------------------------------------------------------------------------

// 내 회원 정보 조회
export async function getMe() {
    const response = await api.get("/users/me");
    return response.data;
}

// 회원 정보 수정
export async function updateMe(data) {
    const response = await api.patch("/users/me", data);
    return response.data;
}

// 비밀번호 변경
export async function changePassword(data) {
    const response = await api.patch("/users/me/password", data);
    return response.data;
}

// 프로필 사진 변경
export async function updateProfileImage(formData) {
    const response = await api.post(
        "/users/me/profile-image",
        formData
    );
    return response.data;
}

// 프로필 사진 삭제
export async function deleteProfileImage() {
    const response = await api.delete("/users/me/profile-image");
    return response.data;
}

// 회원 탈퇴
export async function deleteMe(data) {
    const response = await api.delete("/users/me", { data });
    return response.data;
}


// ------------------------------------------------------------------------

// 즐겨찾기 목록 조회
export async function getFavorites() {
    const response = await api.get("/favorites");
    return response.data;
}

// 즐겨찾기 등록
export async function addFavorite(artistId) {
    const response = await api.post("/favorites", { artistId });
    return response.data;
}

// 즐겨찾기 해제
export async function removeFavorite(artistId) {
    const response = await api.delete(`/favorites/${artistId}`);
    return response.data;
}

// 즐겨찾기 알림 설정
export async function updateFavoriteNotification(artistId, data) {
    const response = await api.patch(
        `/favorites/${artistId}/notification`,
        data
    );
    return response.data;
}
