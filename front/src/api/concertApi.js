import api from "./client";

// ========================================
// 아티스트별 공연 목록 조회
// SCR-003 / SCR-024
// ========================================

export async function getArtistConcerts(
    artistId,
    period = "upcoming",
    limit = 3
) {

    const response = await api.get(
        `/artists/${artistId}/concerts`,
        {
            params: {
                period,
                limit
            }
        }
    );

    return response.data;
}