import { Link } from "react-router-dom";
import { UserRound, Heart, MessageCircle } from "lucide-react";
import "./MusicCard.css";


// 후기 및 감상 공통 컴포넌트
export default function ReviewCard({
    review,
    mine = false,
    concert = false,
    home = false
}) {

    if (!review) return null;

    // 기록 상세 화면 경로
    const path = `/reviews/${review.reviewId}`;


    // ========================================
    // 메인 화면 모드 (SCR-001)
    // ========================================

    if (home) {

        const content = (
            <>
                {/* 아티스트 프로필 이미지 */}
                <div className="home-card-image">

                    {review.artistImageUrl && (
                        <img
                            key={review.artistImageUrl}
                            src={review.artistImageUrl}
                            alt={review.artistName}
                            onError={e => {
                                e.currentTarget.style.display = "none";
                            }}
                        />
                    )}

                </div>


                {/* 후기 정보 */}
                <div className="home-card-info">

                    {/* 후기 제목 */}
                    <strong>
                        {review.title ?? "-"}
                    </strong>

                    {/* 아티스트명 */}
                    <span>
                        {review.artistName ?? "-"}
                    </span>

                    {/* 작성일 */}
                    <span className="home-card-date">
                        {review.createdAt?.slice(0, 10) ?? "-"}
                    </span>

                </div>
            </>
        );


        // 기록 상세 화면 이동
        return review.reviewId ? (

            <Link
                to={path}
                className="home-review-card"
            >
                {content}
            </Link>

        ) : (

            <div className="home-review-card">
                {content}
            </div>

        );
    }


    // 유효한 기록 ID가 없는 경우
    if (!review.reviewId) return null;


    // ========================================
    // 기존 후기 및 감상 모드 (SCR-004, 005, 007)
    // ========================================

    return (
        <Link to={path} className="music-review-card">

            {/* 다른 사용자의 프로필 */}
            {!mine && (
                <div className="review-author">

                    <div className="review-profile">

                        {review.profileImageUrl ? (

                            <img
                                src={review.profileImageUrl}
                                alt={review.nickname}
                            />

                        ) : (

                            <UserRound />

                        )}

                    </div>

                    <span>{review.nickname}</span>

                </div>
            )}


            {/* 제목 및 작성일 */}
            <div className="review-card-header">

                <strong>{review.title}</strong>

                <div className="review-meta">

                    <span>{review.createdAt}</span>

                    {mine && (
                        <span>
                            · {review.isPublic ? "공개" : "비공개"}
                        </span>
                    )}

                </div>

            </div>


            {/* 공연 관람 회차 (SCR-007) */}
            {concert && (
                <div className="review-session">

                    관람 회차: {review.sessionDate ?? "미확인"}

                    {review.sessionNumber != null && (
                        <span> · {review.sessionNumber}회차</span>
                    )}

                </div>
            )}


            {/* 후기 및 감상 본문 */}
            <p className="review-content">
                {review.content}
            </p>


            {/* 공연 후기 첨부 이미지 (SCR-007) */}
            {concert && review.imageUrls?.length > 0 && (
                <div className="review-images">

                    {review.imageUrls.slice(0, 3).map((url, index) => (
                        <img
                            key={index}
                            src={url}
                            alt={`첨부 이미지 ${index + 1}`}
                            loading="lazy"
                        />
                    ))}

                </div>
            )}


            {/* 다른 사용자의 좋아요 및 댓글 수 */}
            {!mine && (
                <div className="review-stats">

                    <span>
                        <Heart size={16} />
                        {review.likeCount}
                    </span>

                    <span>
                        <MessageCircle size={16} />
                        {review.commentCount}
                    </span>

                </div>
            )}

        </Link>
    );
}