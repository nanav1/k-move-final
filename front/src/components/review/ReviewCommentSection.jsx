import {
    UserRound,
    Trash2,
} from "lucide-react";

import EmptyState from "../EmptyState";

import "./ReviewCommentSection.css";


// 기록 상세 화면 공통 댓글 영역
export default function ReviewCommentSection({
    comments = [],
    commentCount = comments.length,

    isLoggedIn = false,
    isPublic = false,
    canInteract = false,

    commentText = "",
    setCommentText,

    commentSubmitting = false,
    commentDeletingId = null,
    commentError = "",

    handleAddComment,
    handleDeleteComment,
}) {

    const busy =
        commentSubmitting || commentDeletingId !== null;

    return (
        <section className="review-comments">

            <h3>
                댓글 {commentCount}
            </h3>


            {/* 1. 댓글 목록 */}
            <div className="review-comment-list">

                {comments.length === 0 && (
                    <EmptyState
                        message="등록된 댓글이 없습니다."
                    />
                )}

                {comments.map((comment) => (

                    <div
                        key={comment.commentId}
                        className="review-comment-item"
                    >

                        {/* 프로필 이미지 */}
                        <div className="review-comment-avatar">

                            {comment.profileImageUrl ? (
                                <img
                                    src={comment.profileImageUrl}
                                    alt={comment.nickname}
                                />
                            ) : (
                                <UserRound size={20} />
                            )}

                        </div>


                        <div className="review-comment-main">

                            {/* 작성자 정보 */}
                            <div className="review-comment-header">

                                <div className="review-comment-author">

                                    <strong>
                                        {comment.nickname}
                                    </strong>

                                    <span>
                                        {comment.createdAt
                                            ?.replace("T", " ")
                                            .slice(0, 16)}
                                    </span>

                                </div>


                                {/* 댓글 삭제 */}
                                {isLoggedIn &&
                                    comment.canDelete === true && (

                                    <button
                                        type="button"
                                        className="review-comment-delete"
                                        title="댓글 삭제"
                                        aria-label="댓글 삭제"
                                        disabled={busy}
                                        onClick={() =>
                                            handleDeleteComment(
                                                comment.commentId
                                            )
                                        }
                                    >
                                        {commentDeletingId === comment.commentId
                                            ? "삭제 중..."
                                            : <Trash2 size={15} />}
                                    </button>

                                )}

                            </div>


                            {/* 댓글 본문 */}
                            <p className="review-comment-text">
                                {comment.content}
                            </p>

                        </div>

                    </div>
                ))}

            </div>


            {/* 댓글 처리 오류 */}
            {commentError && (
                <p
                    className="review-detail-error"
                    role="alert"
                >
                    {commentError}
                </p>
            )}


            {/* 2. 댓글 작성 */}
            {!isPublic ? (

                <p className="review-comment-login-guide">
                    비공개 기록에는 댓글을 작성할 수 없습니다.
                </p>

            ) : canInteract ? (

                <div className="review-comment-form">

                    <textarea
                        aria-label="댓글 내용"
                        placeholder="댓글을 작성해주세요."
                        value={commentText}
                        maxLength={500}
                        disabled={busy}
                        onChange={(event) =>
                            setCommentText(event.target.value)
                        }
                    />

                    <div className="review-comment-actions">

                        <span>
                            {commentText.length} / 500
                        </span>

                        <button
                            type="button"
                            disabled={
                                busy ||
                                !commentText.trim()
                            }
                            onClick={handleAddComment}
                        >
                            {commentSubmitting
                                ? "등록 중..."
                                : "등록"}
                        </button>

                    </div>

                </div>

            ) : (

                <p className="review-comment-login-guide">
                    로그인 후 댓글을 작성할 수 있습니다.
                </p>

            )}

        </section>
    );
}