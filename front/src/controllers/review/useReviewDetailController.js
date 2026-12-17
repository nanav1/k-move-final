import { useState, useEffect, useRef } from "react";
import { useParams, useNavigate } from "react-router-dom";

import { useAuth } from "../../contexts/AuthContext";

import {
    REVIEW_TYPES,
    getReviewDetailData,
    getReviewTypeLabel,
    getReviewEditPath,
    removeReview,
    getComments,
    addComment,
    removeComment,
    toggleLike,
} from "../../models/review/reviewDetailModel";


// SCR-010 기록 상세 Controller
export function useReviewDetailController() {

    const { reviewId } = useParams();
    const navigate = useNavigate();

    const {
        isLoggedIn,
        loading: authLoading,
    } = useAuth();


    // 기록 상세 정보
    const [review, setReview] = useState(null);

    const [concert, setConcert] = useState(null);
    const [album, setAlbum] = useState(null);
    const [song, setSong] = useState(null);

    const [sessions, setSessions] = useState([]);
    const [comments, setComments] = useState([]);


    // 조회 상태
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [retryCount, setRetryCount] = useState(0);


    // 댓글 작성 상태
    const [commentText, setCommentText] = useState("");
    const [commentSubmitting, setCommentSubmitting] = useState(false);
    const [commentDeletingId, setCommentDeletingId] = useState(null);
    const [commentError, setCommentError] = useState("");

    const commentActionRef = useRef(false);


    // 좋아요 상태
    const [likeSubmitting, setLikeSubmitting] = useState(false);
    const [likeError, setLikeError] = useState("");

    const likeActionRef = useRef(false);


    // 기록 삭제 상태
    const [deleting, setDeleting] = useState(false);
    const [deleteError, setDeleteError] = useState("");

    const deletingRef = useRef(false);


    // 이전 화면 요청 결과 반영 방지
    const requestVersionRef = useRef(0);


    // 기록 상세 조회
    useEffect(() => {

        let active = true;

        if (authLoading) return;

        requestVersionRef.current += 1;

        async function loadReview() {

            setLoading(true);
            setError("");

            setReview(null);
            setConcert(null);
            setAlbum(null);
            setSong(null);
            setSessions([]);
            setComments([]);

            setCommentText("");
            setCommentError("");
            setLikeError("");
            setDeleteError("");

            try {

                const result =
                    await getReviewDetailData(reviewId);

                if (!active) return;

                setReview(result.review);

                setConcert(result.concert);
                setAlbum(result.album);
                setSong(result.song);

                setSessions(result.sessions);
                setComments(result.comments);

            } catch (err) {

                if (!active) return;

                setError(
                    err.response?.data?.message ||
                    err.message ||
                    "기록 정보 조회에 실패했습니다."
                );

            } finally {

                if (active) {
                    setLoading(false);
                }
            }
        }

        loadReview();

        return () => {
            active = false;
            requestVersionRef.current += 1;
        };

    }, [
        reviewId,
        retryCount,
        authLoading,
        isLoggedIn,
    ]);


    // 기록 유형 판별
    const isConcert =
        review?.type === REVIEW_TYPES.CONCERT;

    const isAlbum =
        review?.type === REVIEW_TYPES.ALBUM;

    const isSong =
        review?.type === REVIEW_TYPES.SONG;

    const typeLabel =
        getReviewTypeLabel(review?.type);


    // 작성자 여부 확인
    const isMine =
        isLoggedIn && review?.isMine === true;


    // 공개 기록의 커뮤니티 기능 이용 여부
    const canInteract =
        isLoggedIn && review?.isPublic === true;


    // 댓글 목록 재조회
    async function refreshComments(
        version = requestVersionRef.current
    ) {

        const result = await getComments(reviewId);

        if (version !== requestVersionRef.current) return;

        setComments(result);

        setReview((previous) => (
            previous
                ? {
                    ...previous,
                    commentCount: result.length,
                }
                : previous
        ));
    }


    // 댓글 등록
    async function handleAddComment() {

        if (!canInteract || commentActionRef.current) return;

        const content = commentText.trim();

        if (!content || content.length > 500) {

            setCommentError(
                "댓글은 1자 이상 500자 이하로 작성해주세요."
            );

            return;
        }

        const version = requestVersionRef.current;

        commentActionRef.current = true;

        setCommentSubmitting(true);
        setCommentError("");

        try {

            const createdComment =
                await addComment(reviewId, content);

            if (version !== requestVersionRef.current) return;

            setCommentText("");

            setComments((previous) => [
                ...previous,
                createdComment,
            ]);

            setReview((previous) => (
                previous
                    ? {
                        ...previous,
                        commentCount:
                            (previous.commentCount ?? comments.length) + 1,
                    }
                    : previous
            ));

            // 서버의 최신 댓글 목록 반영
            try {

                await refreshComments(version);

            } catch {

                if (version === requestVersionRef.current) {
                    setCommentError(
                        "댓글은 등록되었지만 목록 갱신에 실패했습니다."
                    );
                }
            }

        } catch (err) {

            if (version !== requestVersionRef.current) return;

            setCommentError(
                err.response?.data?.message ||
                err.message ||
                "댓글을 등록하지 못했습니다."
            );

        } finally {

            commentActionRef.current = false;
            setCommentSubmitting(false);
        }
    }


    // 댓글 삭제
    async function handleDeleteComment(commentId) {

        if (
            !isLoggedIn ||
            commentActionRef.current
        ) return;

        const comment = comments.find(
            (item) =>
                String(item.commentId) === String(commentId)
        );

        if (comment?.canDelete !== true) return;

        const confirmed =
            window.confirm("댓글을 삭제하시겠습니까?");

        if (!confirmed) return;

        const version = requestVersionRef.current;

        commentActionRef.current = true;

        setCommentDeletingId(commentId);
        setCommentError("");

        try {

            await removeComment(reviewId, commentId);

            if (version !== requestVersionRef.current) return;

            setComments((previous) =>
                previous.filter(
                    (item) =>
                        String(item.commentId) !== String(commentId)
                )
            );

            setReview((previous) => (
                previous
                    ? {
                        ...previous,
                        commentCount: Math.max(
                            0,
                            (previous.commentCount ?? comments.length) - 1
                        ),
                    }
                    : previous
            ));

            // 서버의 최신 댓글 목록 반영
            try {

                await refreshComments(version);

            } catch {

                if (version === requestVersionRef.current) {
                    setCommentError(
                        "댓글은 삭제되었지만 목록 갱신에 실패했습니다."
                    );
                }
            }

        } catch (err) {

            if (version !== requestVersionRef.current) return;

            setCommentError(
                err.response?.data?.message ||
                err.message ||
                "댓글을 삭제하지 못했습니다."
            );

        } finally {

            commentActionRef.current = false;
            setCommentDeletingId(null);
        }
    }


    // 좋아요 등록 및 취소
    async function handleToggleLike() {

        if (
            !canInteract ||
            !review ||
            likeActionRef.current
        ) return;

        const version = requestVersionRef.current;

        likeActionRef.current = true;

        setLikeSubmitting(true);
        setLikeError("");

        try {

            const result = await toggleLike(
                reviewId,
                review.isLiked === true
            );

            if (version !== requestVersionRef.current) return;

            setReview((previous) => (
                previous
                    ? {
                        ...previous,
                        isLiked: result.isLiked,
                        likeCount: result.likeCount,
                    }
                    : previous
            ));

        } catch (err) {

            if (version !== requestVersionRef.current) return;

            setLikeError(
                err.response?.data?.message ||
                err.message ||
                "좋아요 상태를 변경하지 못했습니다."
            );

        } finally {

            likeActionRef.current = false;
            setLikeSubmitting(false);
        }
    }


    // 기록 수정 화면 이동
    function moveToEdit() {

        if (!isMine) return;

        const path = getReviewEditPath(review);

        if (!path) return;

        navigate(path);
    }


    // 기록 삭제
    async function handleDeleteReview() {

        if (!isMine || deletingRef.current) return;

        const confirmed = window.confirm(
            "기록을 삭제하시겠습니까? 삭제한 기록은 복구할 수 없습니다."
        );

        if (!confirmed) return;

        deletingRef.current = true;

        setDeleting(true);
        setDeleteError("");

        try {

            await removeReview(reviewId);

            navigate("/mypage", {
                replace: true,
            });

        } catch (err) {

            setDeleteError(
                err.response?.data?.message ||
                err.message ||
                "기록을 삭제하지 못했습니다."
            );

        } finally {

            deletingRef.current = false;
            setDeleting(false);
        }
    }


    // 기록 대상 상세 화면 이동
    function moveToTarget() {

        if (isConcert && concert?.concertId) {

            navigate(`/concerts/${concert.concertId}`);
            return;
        }

        if (isAlbum && album?.albumId) {

            navigate(`/albums/${album.albumId}`);
            return;
        }

        if (isSong && song?.songId) {

            navigate(`/songs/${song.songId}`);
            return;
        }
    }


    // 기록 정보 재조회
    function retry() {
        setRetryCount((previous) => previous + 1);
    }


    // View에 전달할 상태 및 처리 함수
    return {

        // 기록 정보
        reviewId,
        review,

        // 기록 대상
        concert,
        album,
        song,
        sessions,

        // 기록 유형
        isConcert,
        isAlbum,
        isSong,
        typeLabel,

        // 회원 및 권한
        isLoggedIn,
        isMine,
        authLoading,
        canInteract,

        // 댓글
        comments,
        commentText,
        setCommentText,
        commentSubmitting,
        commentDeletingId,
        commentError,
        handleAddComment,
        handleDeleteComment,

        // 좋아요
        likeSubmitting,
        likeError,
        handleToggleLike,

        // 화면 이동
        moveToEdit,
        moveToTarget,

        // 조회 상태
        loading: loading || authLoading,
        error,
        retry,

        // 기록 삭제
        deleting,
        deleteError,
        handleDeleteReview,
    };
}