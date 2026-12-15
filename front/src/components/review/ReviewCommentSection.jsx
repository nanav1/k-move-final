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
    isMine = false,

    commentText = "",
    setCommentText,
}) {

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
                                    (isMine || comment.isMine) && (

                                    <button
                                        type="button"
                                        className="review-comment-delete"
                                        title="댓글 삭제 기능 준비 중"
                                        aria-label="댓글 삭제"
                                        disabled
                                    >
                                        <Trash2 size={15} />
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


            {/* 2. 댓글 작성 */}

            {isLoggedIn ? (

                <div className="review-comment-form">

                    <textarea
                        aria-label="댓글 내용"
                        placeholder="댓글을 작성해주세요."
                        value={commentText}
                        onChange={(event) =>
                            setCommentText(event.target.value)
                        }
                    />

                    <div className="review-comment-actions">

                        <button
                            type="button"
                            disabled
                            title="댓글 등록 기능 준비 중"
                        >
                            등록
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