import api from "./client";

async function authPost(path, body) {
    const { data } = await api.get("/auth/csrf");
    const { headerName, token } = data.data;
    return api.post(path, body, { headers: { [headerName]: token } });
}

//---------------------------------------------------
// 회원가입
export async function signup(data) {
    const response = await authPost("/auth/signup", data);
    return response.data;
}

// 이메일 인증
export async function verifyEmail(token) {
    const response = await authPost("/auth/verify-email", { token });
    return response.data;
}

// 인증메일 재발송
export async function resendVerification(email, password) {
    const response = await authPost("/auth/resend-verification", { email, password });
    return response.data;
}

// 로그인
export async function login(data) {
    const response = await authPost("/auth/login", data);
    return response.data;
}

// 로그아웃
export async function logout() {
    const response = await authPost("/auth/logout");
    return response.data;
}


//--------------------------------------------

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

// 프로필 사진 변경
export async function updateProfileImage(formData) {
    const response = await api.post("/users/me/profile-image", formData);
    return response.data;
}

// 회원 탈퇴
export async function deleteMe() {
    const response = await api.delete("/users/me");
    return response.data;
}


//-----------------------------------------------------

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
    const response = await api.patch(`/favorites/${artistId}/notification`, data);
    return response.data;
}