import { Link, useLocation } from "react-router-dom";
import ReviewCard from "../music/ReviewCard";
import EmptyState from "../EmptyState";

// 공연 후기 영역 (SCR-007)
export default function ConcertReviewSection({
    concertId,
    selectedSessionId,
    reviews,
    tab,
    setTab,
    isLoggedIn,
    authLoading,
    reviewAvailable,
    preview
}) {

    const location = useLocation();

    // 공연 후기 작성 화면 경로
    const writePath =
        `/reviews/concert/write?concertId=${concertId}&sessionId=${selectedSessionId}`;

    return (
        <section className="concert-review-section">

            {/* 제목 및 후기 작성 버튼 */}
            <div className="review-section-header">

                <h3>공연 후기</h3>

                {reviewAvailable && !authLoading ? (
                    <Link
                        to={isLoggedIn ? writePath : "/login"}
                        state={isLoggedIn
                            ? undefined
                            : { from: location }}
                        className="review-write-button"
                    >
                        + 후기 작성
                    </Link>
                ) : (
                    <button
                        type="button"
                        className="review-write-button"
                        disabled
                    >
                        + 후기 작성
                    </button>
                )}

            </div>

            {/* 후기 탭 */}
            <div className="review-tabs">

                <button
                    type="button"
                    className={tab === "mine" ? "active" : ""}
                    onClick={() => setTab("mine")}
                >
                    나의 후기
                </button>

                <button
                    type="button"
                    className={tab === "others" ? "active" : ""}
                    onClick={() => setTab("others")}
                >
                    다른 사용자의 후기
                </button>

            </div>

            {/* 후기 작성 안내 */}
            {!reviewAvailable && (
                <p className="concert-review-notice">
                    {preview
                        ? "테스트 화면에서는 후기를 작성할 수 없습니다."
                        : "종료가 확인된 공연 회차만 후기를 작성할 수 있습니다."}
                </p>
            )}

            {/* 후기 목록 */}
            <div className="review-list">

                {authLoading ? (

                    <EmptyState message="회원 정보를 확인 중입니다." />

                ) : tab === "mine" && !isLoggedIn ? (

                    <EmptyState message="작성한 후기가 없습니다." />

                ) : reviews.length === 0 ? (

                    <EmptyState message="후기 API 연동 준비 중입니다." />

                ) : (

                    reviews.map(review => (
                        <ReviewCard
                            key={review.reviewId}
                            review={review}
                            mine={tab === "mine"}
                            concert={true}
                        />
                    ))

                )}

            </div>

        </section>
    );
}