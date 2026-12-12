import api from "../../api/client";

// 개발 모드 활성화 여부 조회
export async function getStatus() {
    const response = await api.get("/dev/status");
    return response.data;
}

// CSRF 토큰 발급
async function getCsrfToken() {
    const response = await api.get("/dev/auth/csrf");
    return response.data.data;
}

// 개발용 간편 로그인
export async function login(role) {
    const { headerName, token } = await getCsrfToken();

    const response = await api.post(
        "/dev/auth/login",
        { role },
        {
            headers: {
                [headerName]: token
            }
        }
    );

    return response.data;
}

// 현재 로그인 계정 조회
export async function getMe() {
    const response = await api.get("/dev/auth/me");
    return response.data;
}

// 로그아웃
export async function logout() {
    const { headerName, token } = await getCsrfToken();

    await api.post(
        "/auth/logout",
        null,
        {
            headers: {
                [headerName]: token
            }
        }
    );

    return { success: true };
}