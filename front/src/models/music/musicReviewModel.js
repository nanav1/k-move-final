import { mockReviews } from "../../mocks/musicMock";

// 앨범별 감상 조회 (SCR-004)
export function getMockAlbumReviews(albumId, memberId, tab) {

    const reviews = [];

    for (let i = 0; i < mockReviews.length; i++) {

        const review = mockReviews[i];

        // 해당 앨범의 감상인지 확인
        if (review.albumId !== albumId) {
            continue;
        }

        // 나의 감상
        if (tab === "mine") {

            if (memberId != null && review.memberId === memberId) {
                reviews.push(review);
            }

        // 다른 사용자의 감상
        } else if (tab === "others") {

            if (review.memberId !== memberId && review.isPublic) {
                reviews.push(review);
            }
        }
    }

    // 작성일 내림차순 정렬
    reviews.sort((a, b) =>
        b.createdAt.localeCompare(a.createdAt)
    );

    return reviews;
}