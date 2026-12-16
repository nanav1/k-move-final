import api from "./client";


// 개인 활동 통계 조회
export async function getArchiveStats() {

    const response = await api.get("/archive/stats");

    return response.data;
}


// 예정 공연 및 예매 조회
export async function getArchiveUpcoming() {

    const response = await api.get("/archive/upcoming");

    return response.data;
}


// 나의 기록 조회
export async function getArchiveRecords(params = {}) {

    const response = await api.get(
        "/archive/records",
        { params }
    );

    return response.data;
}