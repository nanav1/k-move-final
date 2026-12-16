import {
    UserRound,
    Trash2,
    Pencil,
} from "lucide-react";

import EmptyState from "../EmptyState";

import "./ReviewCommentSection.css";

// 기록 상세 화면 공통 댓글 영역
export default function ReviewCommentSection({
    comments = [],
    commentCount = comments.length,

        commentText = "",
    setCommentText,

    editingCommentId,
    editingCommentText = "",
    setEditingCommentText,

    commentLoading = false,
    commentError = "",

    isLoggedIn = false,
    isPublic = false,
    isMine = false,

    handleSubmitComment,
    startEditComment,
    cancelEditComment,
    handleUpdateComment,
    handleDeleteComment,
}) {

    return (
        <section className="review-comments">

            <h3>댓글 {commentCount}</h3>

            {/* 댓글 처리 오류 */}
            {commentError && (
                <p className="review-comment-error" role="alert">
                    {commentError}
                </p>
            )}

            {/* 1. 댓글 목록 */}
            <div className="review-comment-list">

                {comments.length === 0 && (
                    <EmptyState
                        message="등록된 댓글이 없습니다."
                    />
                )}

                {comments.map(comment => (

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

                                    <strong>{comment.nickname}</strong>

                                    <span>
                                        {comment.createdAt
                                            ?.replace("T", " ")
                                            .slice(0, 16)}
                                    </span>

                                </div>

                                {/* 댓글 수정 및 삭제 */}
                                <div className="review-comment-controls">

                                    {isLoggedIn && comment.isMine && (
                                        <button
                                            type="button"
                                            className="review-comment-edit"
                                            aria-label="댓글 수정"
                                            disabled={commentLoading}
                                            onClick={() =>
                                                startEditComment(comment)
                                            }
                                        >
                                            <Pencil size={15} />
                                        </button>
                                    )}

                                    {isLoggedIn && comment.canDelete && (
                                        <button
                                            type="button"
                                            className="review-comment-delete"
                                            aria-label="댓글 삭제"
                                            disabled={commentLoading}
                                            onClick={() =>
                                                handleDeleteComment(comment)
                                            }
                                        >
                                            <Trash2 size={15} />
                                        </button>
                                    )}

                                </div>

                            </div>

                            {/* 댓글 수정 또는 본문 */}
                            {editingCommentId === comment.commentId ? (

                                <div className="review-comment-form">

                                    <textarea
                                        aria-label="댓글 수정 내용"
                                        value={editingCommentText}
                                        maxLength={500}
                                        disabled={commentLoading}
                                        onChange={event =>
                                            setEditingCommentText(
                                                event.target.value
                                            )
                                        }
                                    />

                                    <div className="review-comment-actions">

                                        <span className="review-comment-length">
                                            {editingCommentText.length}/500
                                        </span>

                                        <button
                                            type="button"
                                            className="review-comment-cancel"
                                            disabled={commentLoading}
                                            onClick={cancelEditComment}
                                        >
                                            취소
                                        </button>

                                        <button
                                            type="button"
                                            disabled={
                                                commentLoading ||
                                                !editingCommentText.trim()
                                            }
                                            onClick={handleUpdateComment}
                                        >
                                            저장
                                        </button>

                                    </div>

                                </div>

                            ) : (

                                <p className="review-comment-text">
                                    {comment.content}
                                </p>

                            )}

                        </div>

                    </div>

                ))}

            </div>

            {/* 2. 댓글 작성 */}
            {isLoggedIn && (isPublic || isMine) ? (

                <div className="review-comment-form">

                    <textarea
                        aria-label="댓글 내용"
                        placeholder="댓글을 작성해주세요."
                        value={commentText}
                        maxLength={500}
                        disabled={commentLoading}
                        onChange={event =>
                            setCommentText(event.target.value)
                        }
                    />

                    <div className="review-comment-actions">

                        <span className="review-comment-length">
                            {commentText.length}/500
                        </span>

                        <button
                            type="button"
                            disabled={
                                commentLoading ||
                                !commentText.trim()
                            }
                            onClick={handleSubmitComment}
                        >
                            등록
                        </button>

                    </div>

                </div>

            ) : (

                <p className="review-comment-login-guide">
                    {!isLoggedIn
                        ? "로그인 후 댓글을 작성할 수 있습니다."
                        : "비공개 기록에는 댓글을 작성할 수 없습니다."}
                </p>

            )}

        </section>
    );
}