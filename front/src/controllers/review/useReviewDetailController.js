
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
    submitComment,
    editComment,
    removeComment,
    toggleReviewLike,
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


    // 현재 기록 ID 관리
    const currentReviewIdRef = useRef(reviewId);

    useEffect(() => {
        currentReviewIdRef.current = reviewId;
    }, [reviewId]);


    // 조회 상태
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [retryCount, setRetryCount] = useState(0);


    // 댓글 작성 상태
    const [commentText, setCommentText] = useState("");


    // 댓글 수정 상태
    const [editingCommentId, setEditingCommentId] = useState(null);
    const [editingCommentText, setEditingCommentText] = useState("");


    // 댓글 요청 상태
    const [commentLoading, setCommentLoading] = useState(false);
    const [commentError, setCommentError] = useState("");
    const commentBusyRef = useRef(false);


    // 좋아요 요청 상태
    const [likeLoading, setLikeLoading] = useState(false);
    const [likeError, setLikeError] = useState("");
    const likeBusyRef = useRef(false);


    // 기록 삭제 상태
    const [deleting, setDeleting] = useState(false);
    const [deleteError, setDeleteError] = useState("");
    const deletingRef = useRef(false);


    // 기록 상세 조회
    useEffect(() => {

        let active = true;

        // 회원 인증 확인 후 기록 조회
        if (authLoading) return;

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
            setEditingCommentId(null);
            setEditingCommentText("");

            setCommentError("");
            setLikeError("");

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
        }
    }


    // 댓글 목록 갱신
    async function refreshComments() {

        try {

            const updatedComments = await getComments(reviewId);

            // 다른 기록으로 이동한 경우 갱신하지 않음
            if (currentReviewIdRef.current !== reviewId) return;

            setComments(updatedComments);

            setReview(previous => previous ? {
                ...previous,
                commentCount: updatedComments.length,
            } : previous);

        } catch (err) {

            if (currentReviewIdRef.current !== reviewId) return;

            // 댓글 처리 성공과 목록 갱신 실패를 구분
            setCommentError(
                "댓글 처리는 완료되었으나 목록 갱신에 실패했습니다. 새로고침해주세요."
            );

            console.error("댓글 목록 갱신 실패:", err);
        }
    }


    // 댓글 등록
    async function handleSubmitComment() {

        // 공개 기록 또는 자신의 비공개 기록에 댓글 작성 가능
        if (
            !isLoggedIn ||
            !review ||
            (!review.isPublic && !isMine) ||
            commentBusyRef.current
        ) return;

        commentBusyRef.current = true;

        setCommentLoading(true);
        setCommentError("");

        try {

            await submitComment(reviewId, commentText);

            if (currentReviewIdRef.current !== reviewId) return;

            setCommentText("");

            await refreshComments();

        } catch (err) {

            if (currentReviewIdRef.current !== reviewId) return;

            setCommentError(
                err.response?.data?.message ||
                err.message ||
                "댓글 등록에 실패했습니다."
            );

        } finally {

            commentBusyRef.current = false;
            setCommentLoading(false);
        }
    }


    // 댓글 수정 시작
    function startEditComment(comment) {

        if (
            !isLoggedIn ||
            !comment.isMine ||
            commentBusyRef.current
        ) return;

        setEditingCommentId(comment.commentId);
        setEditingCommentText(comment.content);
        setCommentError("");
    }


    // 댓글 수정 취소
    function cancelEditComment() {

        if (commentBusyRef.current) return;

        setEditingCommentId(null);
        setEditingCommentText("");
        setCommentError("");
    }


    // 댓글 수정 저장
    async function handleUpdateComment() {

        if (
            !isLoggedIn ||
            editingCommentId === null ||
            commentBusyRef.current
        ) return;

        commentBusyRef.current = true;

        setCommentLoading(true);
        setCommentError("");

        try {

            await editComment(
                reviewId,
                editingCommentId,
                editingCommentText
            );

            if (currentReviewIdRef.current !== reviewId) return;

            setEditingCommentId(null);
            setEditingCommentText("");

            await refreshComments();

        } catch (err) {

            if (currentReviewIdRef.current !== reviewId) return;

            setCommentError(
                err.response?.data?.message ||
                err.message ||
                "댓글 수정에 실패했습니다."
            );

        } finally {

            commentBusyRef.current = false;
            setCommentLoading(false);
        }
    }


    // 댓글 삭제
    async function handleDeleteComment(comment) {

        if (
            !isLoggedIn ||
            !comment.canDelete ||
            commentBusyRef.current
        ) return;

        const confirmed = window.confirm(
            "댓글을 삭제하시겠습니까?"
        );

        if (!confirmed) return;

        commentBusyRef.current = true;

        setCommentLoading(true);
        setCommentError("");

        try {

            await removeComment(
                reviewId,
                comment.commentId
            );

            if (currentReviewIdRef.current !== reviewId) return;

            if (editingCommentId === comment.commentId) {

                setEditingCommentId(null);
                setEditingCommentText("");
            }

            await refreshComments();

        } catch (err) {

            if (currentReviewIdRef.current !== reviewId) return;

            setCommentError(
                err.response?.data?.message ||
                err.message ||
                "댓글 삭제에 실패했습니다."
            );

        } finally {

            commentBusyRef.current = false;
            setCommentLoading(false);
        }
    }


    // 좋아요 등록 및 취소
    async function handleToggleLike() {

        // 타인의 공개 기록에만 좋아요 가능
        if (
            !isLoggedIn ||
            !review?.isPublic ||
            isMine ||
            likeBusyRef.current
        ) return;

        likeBusyRef.current = true;

        setLikeLoading(true);
        setLikeError("");

        try {

            const result = await toggleReviewLike(
                reviewId,
                review.isLiked === true
            );

            if (currentReviewIdRef.current !== reviewId) return;

            setReview(previous => previous ? {
                ...previous,
                likeCount: result.likeCount,
                isLiked: result.isLiked,
            } : previous);

        } catch (err) {

            if (currentReviewIdRef.current !== reviewId) return;

            setLikeError(
                err.response?.data?.message ||
                err.message ||
                "좋아요 처리에 실패했습니다."
            );

        } finally {

            likeBusyRef.current = false;
            setLikeLoading(false);
        }
    }


    // 기록 정보 재조회
    function retry() {

        setRetryCount(previous => previous + 1);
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

        // 댓글 작성 및 목록
        comments,
        commentText,
        setCommentText,

        // 댓글 수정 상태
        editingCommentId,
        editingCommentText,
        setEditingCommentText,

        // 댓글 요청 상태
        commentLoading,
        commentError,

        // 댓글 처리 함수
        handleSubmitComment,
        startEditComment,
        cancelEditComment,
        handleUpdateComment,
        handleDeleteComment,

        // 좋아요
        likeLoading,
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
