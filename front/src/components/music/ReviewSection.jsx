import { Link, useLocation } from "react-router-dom";
import ReviewCard from "./ReviewCard";
import EmptyState from "../EmptyState";
import Loading from "../Loading";
import ErrorMessage from "../ErrorMessage";
import "./MusicCard.css";


// 감상 공통 영역 (SCR-004, 005)
export default function ReviewSection({
    reviews = [],
    tab,
    setTab,
    isLoggedIn,
    loading,
    reviewLoading = false,
    reviewError = "",
    onRetry,
    targetType,
    targetId,
    disabled = false,
    pending = false
}) {

    const location = useLocation();

    // 감상 작성 화면 경로
    const writePath =
        `/reviews/music/write?type=${targetType}&id=${targetId}`;

    // 감상 작성 가능 여부
    const canWrite = !disabled && !loading && !!targetId;


    return (
        <section className="music-review-section">

            {/* 감상 영역 제목 및 작성 버튼 */}
            <div className="review-section-header">

                <h3>감상 기록</h3>

                {canWrite ? (

                    <Link
                        to={isLoggedIn ? writePath : "/login"}
                        state={isLoggedIn ? undefined : { from: location }}
                        className="review-write-button"
                    >
                        + 감상 작성
                    </Link>

                ) : (

                    <button
                        type="button"
                        className="review-write-button"
                        disabled
                    >
                        + 감상 작성
                    </button>

                )}

            </div>


            {/* 감상 탭 */}
            <div className="review-tabs">

                <button
                    type="button"
                    className={tab === "mine" ? "active" : ""}
                    onClick={() => setTab("mine")}
                    disabled={!isLoggedIn || loading}
                >
                    나의 감상

                    {tab === "mine" &&
                        !loading &&
                        !reviewLoading &&
                        !reviewError &&
                        !pending &&
                        !disabled &&
                        ` (${reviews.length})`
                    }

                </button>

                <button
                    type="button"
                    className={tab === "others" ? "active" : ""}
                    onClick={() => setTab("others")}
                    disabled={loading}
                >
                    다른 사용자의 감상
                </button>

            </div>


            {/* 감상 목록 */}
            <div className="review-list">

                {loading || reviewLoading ? (

                    <Loading message="감상 정보를 조회 중입니다." />

                ) : disabled || pending ? (

                    <EmptyState message="감상 정보를 불러올 수 없습니다." />

                ) : reviewError ? (

                    <ErrorMessage
                        message={reviewError}
                        onRetry={onRetry}
                    />

                ) : reviews.length === 0 ? (

                    <EmptyState message="감상 기록이 없습니다." />

                ) : (

                    reviews.map(review => (
                        <ReviewCard
                            key={`${review.reviewId}:${review.blockId ?? ""}`}
                            review={review}
                            mine={tab === "mine"}
                            songReview={targetType === "song"}
                        />
                    ))

                )}

            </div>

        </section>
    );
}