import axios from "axios";

// 공통 API 클라이언트
const api = axios.create({
    baseURL: "/api",
    timeout: 30000 // 요청 제한시간 30000 = 30초
});

export default api;