import api from "./client";

// 서버 상태 확인
export async function getHealth() {
    const response = await api.get("/health");
    return response.data;
}