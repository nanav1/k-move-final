import axios from "axios";

// 공통 API 클라이언트
const api = axios.create({
    baseURL: "/api",
    timeout: 3000 // 요청 제한시간 3000 = 3초
});

export default api;