import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import client from "../../api/client";
import EmptyState from "../../components/EmptyState";
import ErrorMessage from "../../components/ErrorMessage";
import Loading from "../../components/Loading";
import "./AdminPage.css";

const PAGE_SIZE = 20;
const REVIEW_TYPES = { CONCERT: "공연 후기", ALBUM: "앨범 감상", SONG: "곡 감상" };

function useResult(url, page, keyword = "") {
    const [requestId, setRequestId] = useState(0);
    const [result, setResult] = useState(null);
    const key = JSON.stringify([url, page, keyword, requestId]);
    const current = result?.key === key ? result : null;

    useEffect(() => {
        if (!url) return;

        const controller = new AbortController();

        async function load() {
            try {
                const response = await client.get(url, {
                    params: { page, limit: PAGE_SIZE, ...(keyword ? { keyword } : {}) },
                    signal: controller.signal
                });

                if (!controller.signal.aborted) {
                    setResult({ key, data: response.data.data });
                }
            } catch (error) {
                if (!controller.signal.aborted) {
                    setResult({
                        key,
                        error: error.response?.data?.message || "목록을 불러오지 못했습니다."
                    });
                }
            }
        }

        load();
        return () => controller.abort();
    }, [key, url, page, keyword]);

    return {
        data: current?.data,
        error: current?.error,
        loading: Boolean(url && !current),
        reload: () => setRequestId(value => value + 1)
    };
}

function Pagination({ page, hasMore, disabled, onPage }) {
    if (page === 1 && !hasMore) return null;

    return (
        <div className="admin-form-actions">
            <button className="admin-button" type="button" disabled={disabled || page === 1}
                onClick={() => onPage(page - 1)}>이전</button>
            <span>{page}페이지</span>
            <button className="admin-button" type="button" disabled={disabled || !hasMore}
                onClick={() => onPage(page + 1)}>다음</button>
        </div>
    );
}

export default function AdminReviewsPage() {
    const [searchText, setSearchText] = useState("");
    const [keyword, setKeyword] = useState("");
    const [page, setPage] = useState(1);
    const [selected, setSelected] = useState(null);
    const [commentPage, setCommentPage] = useState(1);
    const [busy, setBusy] = useState(false);
    const [actionError, setActionError] = useState("");

    const reviews = useResult("/admin/reviews", page, keyword);
    const comments = useResult(
        selected ? `/admin/reviews/${selected.reviewId}/comments` : null,
        commentPage
    );

    function search(event) {
        event.preventDefault();
        setSelected(null);
        setActionError("");
        setPage(1);
        setKeyword(searchText.trim());
        reviews.reload();
    }

    function openComments(review) {
        setCommentPage(1);
        setSelected(review);
        setActionError("");
        comments.reload();
    }

    async function remove(reviewId, commentId = null) {
        if (busy) return;

        const deletingReview = commentId === null;
        const message = deletingReview
            ? "게시글과 첨부 이미지, 댓글을 삭제할까요?"
            : "이 댓글을 삭제할까요?";
        if (!window.confirm(message)) return;

        setBusy(true);
        setActionError("");

        try {
            const url = deletingReview
                ? `/admin/reviews/${reviewId}`
                : `/admin/reviews/${reviewId}/comments/${commentId}`;
            await client.delete(url);

            if (deletingReview) {
                if (selected?.reviewId === reviewId) setSelected(null);
                if (page > 1 && reviews.data?.items.length === 1) {
                    setPage(page - 1);
                } else {
                    reviews.reload();
                }
            } else if (commentPage > 1 && comments.data?.items.length === 1) {
                setCommentPage(commentPage - 1);
            } else {
                comments.reload();
            }
        } catch (error) {
            setActionError(error.response?.data?.message || "삭제하지 못했습니다.");
        } finally {
            setBusy(false);
        }
    }

    return (
        <div className="admin-management">
            <h1>게시글 관리</h1>

            <section className="admin-panel">
                <h2>공개 게시글</h2>
                <form className="admin-search" onSubmit={search}>
                    <input
                        type="search"
                        aria-label="게시글 제목"
                        placeholder="게시글 제목"
                        maxLength={255}
                        value={searchText}
                        onChange={event => setSearchText(event.target.value)}
                    />
                    <button className="admin-button" type="submit" disabled={busy}>검색</button>
                </form>

                {actionError && <ErrorMessage message={actionError} />}

                {reviews.loading ? <Loading /> : reviews.error ? (
                    <ErrorMessage message={reviews.error} onRetry={reviews.reload} />
                ) : reviews.data?.items.length ? (
                    <div className="dashboard-table-scroll">
                        <table className="admin-table">
                            <thead>
                                <tr><th>제목</th><th>유형</th><th>작성자</th><th>작성일</th><th>관리</th></tr>
                            </thead>
                            <tbody>
                                {reviews.data.items.map(review => (
                                    <tr key={review.reviewId}>
                                        <td><Link to={`/reviews/${review.reviewId}`}>{review.title}</Link></td>
                                        <td>{REVIEW_TYPES[review.reviewType] ?? review.reviewType}</td>
                                        <td>{review.author}</td>
                                        <td>{review.createdAt?.slice(0, 10) ?? "-"}</td>
                                        <td>
                                            <button className="admin-button" type="button" disabled={busy}
                                                onClick={() => openComments(review)}>댓글 보기</button>{" "}
                                            <button className="admin-button admin-button-danger" type="button" disabled={busy}
                                                onClick={() => remove(review.reviewId)}>삭제</button>
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                ) : <EmptyState message="공개 게시글이 없습니다." />}

                <Pagination page={page} hasMore={reviews.data?.hasMore}
                    disabled={busy || reviews.loading} onPage={setPage} />
            </section>

            {selected && (
                <section className="admin-panel">
                    <div className="admin-panel-header">
                        <h2>{selected.title}의 댓글</h2>
                        <button className="admin-button" type="button" disabled={busy}
                            onClick={() => setSelected(null)}>닫기</button>
                    </div>

                    {comments.loading ? <Loading /> : comments.error ? (
                        <ErrorMessage message={comments.error} onRetry={comments.reload} />
                    ) : comments.data?.items.length ? (
                        <div className="dashboard-table-scroll">
                            <table className="admin-table">
                                <thead>
                                    <tr><th>작성자</th><th>댓글</th><th>작성일</th><th>관리</th></tr>
                                </thead>
                                <tbody>
                                    {comments.data.items.map(comment => (
                                        <tr key={comment.commentId}>
                                            <td>{comment.author}</td>
                                            <td>{comment.content}</td>
                                            <td>{comment.createdAt?.slice(0, 10) ?? "-"}</td>
                                            <td>
                                                <button className="admin-button admin-button-danger" type="button"
                                                    disabled={busy}
                                                    onClick={() => remove(selected.reviewId, comment.commentId)}>
                                                    삭제
                                                </button>
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                    ) : <EmptyState message="등록된 댓글이 없습니다." />}

                    <Pagination page={commentPage} hasMore={comments.data?.hasMore}
                        disabled={busy || comments.loading} onPage={setCommentPage} />
                </section>
            )}
        </div>
    );
}