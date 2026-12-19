import { useState, useEffect, useMemo, useRef } from "react";
import { useSearchParams, useParams, useNavigate } from "react-router-dom";
import { validateConcertReview } from
    "../../models/review/reviewValidationModel";

import {
    getConcertReviewTarget,
    createTrackGroups,
    hasSessionTrackReview,
} from "../../models/review/concertReviewModel";

import {
    REVIEW_TYPES,
    getReviewEditData,
} from "../../models/review/reviewDetailModel";

import { useReviewSubmitController } from
    "./useReviewSubmitController";

import { saveReview } from
    "../../models/review/reviewSaveModel";

// SCR-008 공연 후기 작성·수정 Controller
export function useConcertReviewController() {

    const navigate = useNavigate();

    // URL 파라미터
    const [searchParams] = useSearchParams();
    const { reviewId } = useParams();

    const isEdit = Boolean(reviewId);

    const queryConcertId = searchParams.get("concertId");
    const querySessionId = searchParams.get("sessionId");

    const [editConcertId, setEditConcertId] = useState(null);

    const concertId = isEdit
        ? editConcertId
        : queryConcertId;


    // 공연 정보
    const [concert, setConcert] = useState(null);
    const [sessions, setSessions] = useState([]);
    const [setlist, setSetlist] = useState([]);

    const [selectedSessionIds, setSelectedSessionIds] =
        useState([]);

    const [sessionError, setSessionError] = useState("");

    const [unavailableSetlistCount, setUnavailableSetlistCount] = useState(0);


    // 후기 작성 상태
    const [title, setTitle] = useState("");
    const [content, setContent] = useState(null);
    const [initialContent, setInitialContent] = useState(null);
    const [isPublic, setIsPublic] = useState(false);


    // 첨부 이미지 파일 관리
    const imageFilesRef = useRef(new Map());


    // 업로드 완료 이미지 주소 관리
    const uploadedUrlsRef = useRef(new Map());

    // 조회 상태
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [retryCount, setRetryCount] = useState(0);


        // 선택한 회차의 세트리스트
    const trackGroups = useMemo(() => {

        return createTrackGroups(
            sessions,
            setlist,
            selectedSessionIds
        );

    }, [sessions, setlist, selectedSessionIds]);


    // 후기 등록·수정
    const {
        submitting,
        submitError,
        setSubmitError,
        submitReview,
    } = useReviewSubmitController({

        validate: () => validateConcertReview({
            title,
            content,
            sessions,
            selectedSessionIds,
            trackGroups,
        }),

        saveReview: () => saveReview(reviewId, {
            type: REVIEW_TYPES.CONCERT,
            targetId: concertId,
            title,
            content,
            isPublic,
            selectedSessionIds,
            trackGroups,
        }, imageFilesRef.current, uploadedUrlsRef.current),

        onSuccess: (review) => {
            navigate(`/reviews/${review.reviewId}`);
        },

    });

    // 공연 정보 및 기존 후기 조회
    useEffect(() => {

        let active = true;

        async function loadConcert() {

            setLoading(true);
            setError("");
            setSubmitError("");
            setSessionError("");

            setConcert(null);
            setSessions([]);
            setSetlist([]);
            setSelectedSessionIds([]);

            setTitle("");
            setContent(null);
            setInitialContent(null);
            setIsPublic(false);
            setEditConcertId(null);

            try {

                let targetConcertId = queryConcertId;
                let savedReview = null;
                let savedSessionIds = [];

                // 수정 모드
                if (isEdit) {

                    const detail = await getReviewEditData(
                        reviewId,
                        [REVIEW_TYPES.CONCERT]
                    );

                    if (!active) return;

                    savedReview = detail.review;

                    targetConcertId =
                        detail.concert?.concertId;

                    savedSessionIds = detail.sessions
                        .filter((session) =>
                            session.attended === true
                        )
                        .map((session) =>
                            String(session.sessionId)
                        );

                    setEditConcertId(targetConcertId);
                }

                if (!targetConcertId) {
                    throw new Error(
                        "공연 정보가 지정되지 않았습니다."
                    );
                }

                // 공연 기본 정보 조회
                const result = await getConcertReviewTarget(
                    targetConcertId
                );

                if (!active) return;

                if (result.pending) {
                    throw new Error(
                        "공연 정보를 아직 불러올 수 없습니다."
                    );
                }

                if (!result.concert) {
                    throw new Error(
                        "공연 정보를 찾을 수 없습니다."
                    );
                }

                setConcert(result.concert);
                setSessions(result.sessions);
                setSetlist(result.setlist);
                setUnavailableSetlistCount(result.unavailableSetlistCount);

                // 수정 모드의 기존 후기 복원
                if (savedReview) {

                    const validSessionIds = result.sessions.map(
                        (session) => String(session.sessionId)
                    );

                    const invalidSession = savedSessionIds.some(
                        (id) => !validSessionIds.includes(id)
                    );

                    if (invalidSession) {
                        throw new Error(
                            "기존 관람 회차 정보를 불러올 수 없습니다."
                        );
                    }

                    setSelectedSessionIds(savedSessionIds);

                    setTitle(savedReview.title ?? "");
                    setContent(savedReview.content);
                    setInitialContent(savedReview.content);
                    setIsPublic(savedReview.isPublic === true);

                } else {

                    // 신규 작성 시 전달받은 회차 선택
                    const initialSession = result.sessions.find(
                        (session) =>
                            String(session.sessionId) ===
                            querySessionId
                    );

                    setSelectedSessionIds(
                        initialSession
                            ? [String(initialSession.sessionId)]
                            : []
                    );
                }

            } catch (err) {

                if (!active) return;

                setError(
                    err.message ||
                    "공연 정보 조회에 실패했습니다."
                );

            } finally {

                if (active) {
                    setLoading(false);
                }
            }
        }

        loadConcert();

        return () => {
            active = false;
        };

    }, [
        queryConcertId,
        querySessionId,
        reviewId,
        isEdit,
        retryCount,
        setSubmitError,
    ]);


    // 관람 회차 선택 및 해제
    function toggleSession(id) {

        setSessionError("");

        const targetId = String(id);

        const exists = sessions.some(
            (session) =>
                String(session.sessionId) === targetId
        );

        if (!exists) return;

        // 이미 선택된 회차 해제
        if (selectedSessionIds.includes(targetId)) {

            // 곡별 감상이 존재하는 회차는 해제 불가
            if (hasSessionTrackReview(content, targetId)) {

                setSessionError(
                    "해당 회차의 곡별 감상을 삭제한 후 선택을 해제해주세요."
                );

                return;
            }

            setSelectedSessionIds((previous) =>
                previous.filter((id) => id !== targetId)
            );

            return;
        }

        // 새로운 회차 선택
        setSelectedSessionIds((previous) =>
            [...previous, targetId]
        );
    }




    // 공연 정보 재조회
    function retry() {
        setRetryCount((previous) => previous + 1);
    }


    return {
        reviewId,
        isEdit,
        concertId,

        // 공연 정보
        concert,
        sessions,
        selectedSessionIds,
        toggleSession,
        trackGroups,
        sessionError,

        unavailableSetlistCount,

        // 후기 작성
        title,
        setTitle,
        content,
        setContent,
        initialContent,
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