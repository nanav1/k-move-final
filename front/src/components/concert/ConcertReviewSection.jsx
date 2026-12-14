import { Link, useLocation } from "react-router-dom";
import ReviewCard from "../music/ReviewCard";
import EmptyState from "../EmptyState";


// 공연 후기 영역 (SCR-007)
export default function ConcertReviewSection({
    concertId,
    selectedSessionId,
    reviews = [],
    tab,
    setTab,
    isLoggedIn,
    authLoading,
    reviewAvailable,
    preview,
    pending = true
}) {

    const location = useLocation();

    // 공연 후기 작성 화면 경로
    const writePath =
        `/reviews/concert/write?concertId=${concertId}&sessionId=${selectedSessionId}`;

    // 후기 작성 가능 여부
    const canWrite =
        !!concertId &&
        selectedSessionId != null &&
        reviewAvailable &&
        !authLoading &&
        !preview;


    return (
        <section className="concert-review-section">

            {/* 제목 및 후기 작성 버튼 */}
            <div className="review-section-header">

                <h3>공연 후기</h3>

                {canWrite ? (

                    <Link
                        to={isLoggedIn ? writePath : "/login"}
                        state={
                            isLoggedIn
                                ? undefined
                                : { from: location }
                        }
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


            {/* 후기 작성 제한 안내 */}
            {!reviewAvailable && concertId && !preview && (
                <p className="concert-review-notice">
                    종료가 확인된 공연 회차만 후기를 작성할 수 있습니다.
                </p>
            )}


            {/* 후기 목록 */}
            <div className="review-list">

                {authLoading ? (

                    <EmptyState message="회원 정보를 확인 중입니다." />

                ) : tab === "mine" && !isLoggedIn ? (

                    <EmptyState message="로그인 후 확인할 수 있습니다." />

                ) : !concertId || pending ? (

                    <EmptyState message="후기 정보를 불러올 수 없습니다." />

                ) : reviews.length === 0 ? (

                    <EmptyState message="등록된 후기가 없습니다." />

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