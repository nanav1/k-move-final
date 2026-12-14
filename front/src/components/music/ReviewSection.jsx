import { Link, useLocation } from "react-router-dom";
import ReviewCard from "./ReviewCard";
import EmptyState from "../EmptyState";
import "./MusicCard.css";

// 감상 공통 영역 (SCR-004, 005)
export default function ReviewSection({
    reviews,
    tab,
    setTab,
    isLoggedIn,
    loading,
    targetType,
    targetId
}) {

    

    const location = useLocation();
    // 감상 작성 화면 경로
    const writePath =
        `/reviews/music/write?type=${targetType}&id=${targetId}`;

    return (
        <section className="music-review-section">

            {/* 감상 영역 제목 및 작성 버튼 */}
            <div className="review-section-header">

                <h3>감상 기록</h3>

                <Link
                    to={isLoggedIn ? writePath : "/login"}
                    state={isLoggedIn ? undefined : { from: location }}
                    className="review-write-button"
                >
                    + 감상 작성
                </Link>

            </div>

            {/* 감상 탭 */}
            <div className="review-tabs">

                <button
                    className={tab === "mine" ? "active" : ""}
                    onClick={() => setTab("mine")}
                >
                    나의 감상
                    {tab === "mine" && !loading
                        ? ` (${reviews.length})`
                        : ""}
                </button>

                <button
                    className={tab === "others" ? "active" : ""}
                    onClick={() => setTab("others")}
                >
                    다른 사용자의 감상
                </button>

            </div>

            {/* 감상 목록 */}
            <div className="review-list">

                {loading ? (
                    <p>감상 정보를 확인 중입니다.</p>
                ) : reviews.length === 0 ? (
                    <EmptyState message="감상 기록이 없습니다." />
                ) : (
                    reviews.map(review => (
                        <ReviewCard
                            key={review.reviewId}
                            review={review}
                            mine={tab === "mine"}
                        />
                    ))
                )}

            </div>

        </section>
    );
}