import { Link } from "react-router-dom";
import { UserRound, Heart, MessageCircle } from "lucide-react";
import "./MusicCard.css";

// 감상 공통 컴포넌트
export default function ReviewCard({ review, mine = false }) {

    // 기록 상세 화면 경로
    const path = `/reviews/${review.reviewId}`;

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

            {/* 감상 제목 및 작성일 */}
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

            {/* 감상 본문 */}
            <p className="review-content">
                {review.content}
            </p>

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