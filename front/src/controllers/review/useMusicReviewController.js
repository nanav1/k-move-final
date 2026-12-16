import { useState, useEffect, useMemo, useRef } from "react";
import { useSearchParams, useParams, useNavigate } from "react-router-dom";

import { validateReview } from
    "../../models/review/reviewValidationModel";

import {
    REVIEW_TYPES,
    getReviewEditData,
} from "../../models/review/reviewDetailModel";

import {
    getMusicReviewTarget,
    createAlbumTrackGroups,
} from "../../models/review/musicReviewModel";

import { useReviewSubmitController } from
    "./useReviewSubmitController";

import { saveReview } from
    "../../models/review/reviewSaveModel";

// SCR-009 음악 감상 작성 Controller
export function useMusicReviewController() {

    const navigate = useNavigate();


    // URL 파라미터
    const [searchParams] = useSearchParams();
    const { reviewId } = useParams();

    const isEdit = Boolean(reviewId);

    const queryType = searchParams.get("type");
    const queryId = searchParams.get("id");

    const [editType, setEditType] = useState(null);
    const [editTargetId, setEditTargetId] = useState(null);

    const type = isEdit ? editType : queryType;
    const id = isEdit ? editTargetId : queryId;

    const isAlbum = type === "album";
    const isSong = type === "song";


    
    // 음악 정보
    

    const [album, setAlbum] = useState(null);
    const [song, setSong] = useState(null);
    const [tracks, setTracks] = useState([]);


    
    // 감상 작성 상태
    

    const [title, setTitle] = useState("");
    const [content, setContent] = useState(null);
    const [isPublic, setIsPublic] = useState(false);
    const [initialContent, setInitialContent] = useState(null);


    
    // 조회 상태
    

    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [retryCount, setRetryCount] = useState(0);

    // 첨부 이미지 파일 관리
    const imageFilesRef = useRef(new Map());

    // 업로드 완료 이미지 주소 관리
    const uploadedUrlsRef = useRef(new Map());
    
    // 감상 대상 음악 정보 조회
    

     // 앨범 수록곡 그룹 생성
    

    const trackGroups = useMemo(() => {

        // 곡 감상에서는 수록곡 선택 영역 미표시
        if (!isAlbum) return null;

        if (!album) return [];

        return createAlbumTrackGroups(
            album.albumId,
            tracks
        );

    }, [isAlbum, album, tracks]);

    // 감상 등록·수정
    const {
        submitting,
        submitError,
        setSubmitError,
        submitReview,
    } = useReviewSubmitController({

        validate: () => validateReview({
            title,
            content,
            trackGroups,
        }),

        saveReview: () => saveReview(reviewId, {
            type: isAlbum
                ? REVIEW_TYPES.ALBUM
                : REVIEW_TYPES.SONG,
            targetId: id,
            title,
            content,
            isPublic,
            trackGroups,
        }, imageFilesRef.current, uploadedUrlsRef.current),

        onSuccess: (review) => {
            navigate(`/reviews/${review.reviewId}`);
        },

    });

    // 감상 대상 및 기존 기록 조회
    useEffect(() => {

        let active = true;

        async function loadMusic() {

            setLoading(true);
            setError("");
            setSubmitError("");

            setAlbum(null);
            setSong(null);
            setTracks([]);

            setTitle("");
            setContent(null);
            setInitialContent(null);
            setIsPublic(false);

            setEditType(null);
            setEditTargetId(null);

            try {

                let targetType = queryType;
                let targetId = queryId;
                let savedReview = null;

                // 수정 모드
                if (isEdit) {

                    const detail = await getReviewEditData(
                        reviewId,
                        [REVIEW_TYPES.ALBUM, REVIEW_TYPES.SONG]
                    );

                    if (!active) return;

                    savedReview = detail.review;

                    targetType =
                        savedReview.type === REVIEW_TYPES.ALBUM
                            ? "album"
                            : "song";

                    targetId =
                        targetType === "album"
                            ? detail.album?.albumId
                            : detail.song?.songId;

                    setEditType(targetType);
                    setEditTargetId(targetId);
                }

                // 음악 기본 정보 조회
                const result = await getMusicReviewTarget(
                    targetType,
                    targetId
                );

                if (!active) return;

                if (targetType === "album") {
                    setAlbum(result.album);
                    setTracks(result.tracks ?? []);
                }

                if (targetType === "song") {
                    setSong(result.song);
                }

                // 기존 감상 내용 복원
                if (savedReview) {
                    setTitle(savedReview.title ?? "");
                    setContent(savedReview.content);
                    setInitialContent(savedReview.content);
                    setIsPublic(savedReview.isPublic === true);
                }

            } catch (err) {

                if (!active) return;

                setError(
                    err.message ||
                    "음악 정보 조회에 실패했습니다."
                );

            } finally {

                if (active) {
                    setLoading(false);
                }
            }
        }

        loadMusic();

        return () => {
            active = false;
        };
    }, [
        queryType,
        queryId,
        reviewId,
        isEdit,
        retryCount,
        setSubmitError,
    ]);


    
   


    
    // 음악 정보 재조회
    

    function retry() {
        setRetryCount((previous) => previous + 1);
    }


    
    // View에 전달할 상태 및 처리 함수
    

    return {

        // 감상 대상
        type,
        id,
        isAlbum,
        isSong,

        reviewId,
        isEdit,
        initialContent,

        // 음악 정보
        album,
        song,
        tracks,
        trackGroups,

        // 감상 작성
        title,
        setTitle,
        content,
        setContent,
        isPublic,
        setIsPublic,
        
        imageFilesRef,

        // 저장 상태
        submitting,
        submitError,
        submitReview,

        // 조회 상태
        loading,
        error,
        retry,
    };
}