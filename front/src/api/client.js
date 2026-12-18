import axios from "axios";

// 공통 API 클라이언트
const api = axios.create({
    baseURL: "/api",
    timeout: 30000,
    withCredentials: true
});

// CSRF 검증 대상 HTTP 메서드
const csrfMethods = ["post", "put", "patch", "delete"];

// 공통 요청 인터셉터
api.interceptors.request.use(async (config) => {

    const method = config.method?.toLowerCase();

    // CSRF 토큰 발급 및 요청 헤더 설정
    if (csrfMethods.includes(method)) {

        const response = await api.get("/auth/csrf");

        const { headerName, token } = response.data.data;

        config.headers[headerName] = token;
    }

    return config;
});

export default api;