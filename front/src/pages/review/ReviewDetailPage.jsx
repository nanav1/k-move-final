import ReviewCommentSection from
    "../../components/review/ReviewCommentSection";

import {
    UserRound,
    Heart,
    MessageCircle,
    Pencil,
    Trash2,
    Lock,
    Globe,
    ChevronRight,
} from "lucide-react";

import { useReviewDetailController } from
    "../../controllers/review/useReviewDetailController";

import ConcertCard from "../../components/music/ConcertCard";
import AlbumCard from "../../components/music/AlbumCard";
import SongCard from "../../components/music/SongCard";

import ReviewContent from "../../components/review/ReviewContent";

import Loading from "../../components/Loading";
import ErrorMessage from "../../components/ErrorMessage";
import EmptyState from "../../components/EmptyState";

import "../concert/Concert.css";
import "./ReviewDetailPage.css";


// SCR-010 기록 상세 화면
export default function ReviewDetailPage() {

    const {
        review,

        concert,
        album,
        song,
        sessions,

        isConcert,
        isAlbum,
        isSong,

        isLoggedIn,
        isMine,

        // 댓글
        comments,
        commentText,
        setCommentText,

        editingCommentId,
        editingCommentText,
        setEditingCommentText,

        commentLoading,
        commentError,

        handleSubmitComment,
        startEditComment,
        cancelEditComment,
        handleUpdateComment,
        handleDeleteComment,

        // 좋아요
        likeLoading,
        likeError,
        handleToggleLike,

        moveToEdit,
        moveToTarget,

        loading,
        error,
        retry,

        deleting,
        deleteError,
        handleDeleteReview,

    } = useReviewDetailController();


    // 로딩 상태
    if (loading) {
        return (
            <Loading message="기록 정보를 조회 중입니다." />
        );
    }


    // 조회 오류
    if (error) {
        return (
            <ErrorMessage
                message={error}
                onRetry={retry}
            />
        );
    }


    // 기록 정보 없음
    if (!review) {
        return (
            <EmptyState message="기록 정보가 없습니다." />
        );
    }


    const hasTarget = Boolean(
        (isConcert && concert?.concertId) ||
        (isAlbum && album?.albumId) ||
        (isSong && song?.songId)
    );


    return (
        <div className="review-detail-page">

            {/* 1. 기록 대상 기본 정보 */}


            <section className="review-detail-target">

                {isConcert && concert && (
                    <ConcertCard
                        concert={concert}
                        detail={true}
                    />
                )}

                {isAlbum && album && (
                    <AlbumCard
                        album={album}
                        detail={true}
                        trackCount={album.trackCount ?? null}
                    />
                )}

                {isSong && song && (
                    <SongCard
                        song={song}
                        detail={true}
                    />
                )}

                {hasTarget ? (
                    <button
                        type="button"
                        className="review-detail-target-link"
                        onClick={moveToTarget}
                    >
                        {isConcert && "공연 상세 보기"}
                        {isAlbum && "앨범 상세 보기"}
                        {isSong && "곡 상세 보기"}

                        <ChevronRight size={16} />
                    </button>
                ) : (
                    <EmptyState message="연결된 상세 정보가 없습니다." />
                )}

            </section>


            {/* 2. 공연 관람 회차 */}
            {isConcert && sessions.length > 0 && (
                <div className="review-detail-sessions">

                    {sessions.map((session) => (
                        <div
                            key={session.sessionId}
                            className={
                                `review-detail-session ${
                                    session.attended ? "attended" : ""
                                }`
                            }
                        >
                            <input
                                type="checkbox"
                                checked={session.attended === true}
                                disabled
                                aria-label="관람 여부"
                            />

                            <span>
                                {session.concertDate
                                    ?.replace("T", " ")
                                    .slice(0, 16)}

                                {session.sessionNumber != null &&
                                    ` · ${session.sessionNumber}회차`}
                            </span>
                        </div>
                    ))}

                </div>
            )}

            {/* 3. 기록 제목 및 작성자 */}

            <article className="review-detail-article">

                <header className="review-detail-header">

                    <h1>{review.title}</h1>

                    <div className="review-detail-meta">

                        {/* 작성자 프로필 */}
                        <div className="review-detail-author">

                            <div className="review-detail-avatar">

                                {review.profileImageUrl ? (
                                    <img
                                        src={review.profileImageUrl}
                                        alt={review.nickname}
                                    />
                                ) : (
                                    <UserRound size={22} />
                                )}

                            </div>

                            <div className="review-detail-author-info">

                                <strong>
                                    {review.nickname}
                                </strong>

                                <span>
                                    {review.createdAt
                                        ?.replace("T", " ")
                                        .slice(0, 16)}
                                </span>

                            </div>

                        </div>


                        {/* 작성자 전용 영역 */}
                        {isMine && (
                            <div className="review-detail-owner-actions">

                                <span className="review-detail-visibility">

                                    {review.isPublic
                                        ? <Globe size={14} />
                                        : <Lock size={14} />}

                                    {review.isPublic
                                        ? "공개"
                                        : "비공개"}

                                </span>

                                <button
                                    type="button"
                                    onClick={moveToEdit}
                                    disabled={deleting}
                                >
                                    <Pencil size={15} />
                                    수정
                                </button>

                                <button
                                    type="button"
                                    className="review-detail-delete"
                                    disabled={deleting}
                                    onClick={handleDeleteReview}
                                >
                                    <Trash2 size={15} />
                                    {deleting ? "삭제 중..." : "삭제"}
                                </button>

                            </div>
                        )}

                    </div>

                </header>

                {deleteError && (
                    <p className="review-detail-error" role="alert">
                        {deleteError}
                    </p>
                )}


                {/* 4. 기록 본문 */}

                <div className="review-detail-body">

                    <ReviewContent
                        content={review.content}
                    />

                </div>


                {/* 5. 좋아요 및 댓글 수 */}

                <div className="review-detail-reactions">

                    <button
                        type="button"
                        className={
                            `review-detail-like ${
                                review.isLiked ? "liked" : ""
                            }`
                        }
                        disabled={
                            !isLoggedIn ||
                            isMine ||
                            !review.isPublic ||
                            likeLoading
                        }
                        onClick={handleToggleLike}
                        aria-label={review.isLiked ? "좋아요 취소" : "좋아요"}
                        aria-pressed={review.isLiked === true}
                    >
                        <Heart
                            size={20}
                            fill={
                                review.isLiked
                                    ? "currentColor"
                                    : "none"
                            }
                        />

                        {review.likeCount ?? 0}

                    </button>

                    <span className="review-detail-comment-count">

                        <MessageCircle size={20} />

                        {review.commentCount ?? comments.length}

                    </span>

                </div>

                {/* 좋아요 처리 오류 */}
                {likeError && (
                    <p
                        className="review-detail-error"
                        role="alert"
                    >
                        {likeError}
                    </p>
                )}

            </article>


            {/* 6. 댓글 영역 */}

            <ReviewCommentSection
                comments={comments}
                commentCount={review.commentCount ?? comments.length}

                isLoggedIn={isLoggedIn}
                isPublic={review.isPublic}
                isMine={isMine}

                commentText={commentText}
                setCommentText={setCommentText}

                editingCommentId={editingCommentId}
                editingCommentText={editingCommentText}
                setEditingCommentText={setEditingCommentText}
                

                commentLoading={commentLoading}
                commentError={commentError}

                handleSubmitComment={handleSubmitComment}
                startEditComment={startEditComment}
                cancelEditComment={cancelEditComment}
                handleUpdateComment={handleUpdateComment}
                handleDeleteComment={handleDeleteComment}
            />

                    </div>
                );
}