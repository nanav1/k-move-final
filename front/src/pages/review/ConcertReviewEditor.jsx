import { useNavigate } from "react-router-dom";

import { useConcertReviewController } from
    "../../controllers/review/useConcertReviewController";

import ConcertCard from "../../components/music/ConcertCard";
import ReviewEditor from "../../components/review/ReviewEditor";

import Loading from "../../components/Loading";
import ErrorMessage from "../../components/ErrorMessage";
import EmptyState from "../../components/EmptyState";

import "../concert/Concert.css";
import "./ReviewWritePage.css";


// SCR-008 공연 후기 작성·수정 화면
export default function ConcertReviewEditor() {

    const navigate = useNavigate();

    const {
        reviewId,
        isEdit,
        concertId,

        concert,
        sessions,
        selectedSessionIds,
        toggleSession,
        sessionError,
        trackGroups,

        title,
        setTitle,
        setContent,
        initialContent,
        isPublic,
        setIsPublic,

        submitError,
        submitReview,
        
        submitting,

        imageFilesRef,

        loading,
        error,
        retry,

    } = useConcertReviewController();


    // 로딩 상태
    if (loading) {
        return (
            <Loading message="공연 정보를 조회 중입니다." />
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


    // 공연 정보 없음
    if (!concert) {
        return (
            <EmptyState message="공연 정보가 없습니다." />
        );
    }


    return (
        <div className="review-write-page">

            {/* 화면 제목 */}
            <h2 className="review-page-title">
                {isEdit ? "공연 후기 수정" : "공연 후기 작성"}
            </h2>


            {/* 공연 기본 정보 */}
            <ConcertCard
                concert={concert}
                detail={true}
            />


            {/* 관람 회차 선택 */}
            <section className="review-session-section">

                <h3>관람 회차</h3>

                {sessions.length === 0 ? (

                    <EmptyState
                        message="후기를 작성할 수 있는 공연 회차가 없습니다."
                    />

                ) : (

                    <div className="review-session-options">

                        {sessions.map((session) => {

                            const id = String(session.sessionId);

                            const selected =
                                selectedSessionIds.includes(id);

                            return (
                                <label
                                    key={id}
                                    className={
                                        `review-session-option ${
                                            selected ? "selected" : ""
                                        }`
                                    }
                                >
                                    <input
                                        type="checkbox"
                                        checked={selected}
                                        onChange={() =>
                                            toggleSession(id)
                                        }
                                    />

                                    <span>
                                        {session.concertDate
                                            ?.replace("T", " ")
                                            .slice(0, 16)}
                                    </span>

                                    <span className="review-session-number">
                                        {session.sessionNumber}회차
                                    </span>

                                </label>
                            );
                        })}

                    </div>
                )}

                <p className="review-session-guide">
                    여러 회차를 선택하여 하나의 후기로 기록할 수 있습니다.
                </p>

                {sessionError && (
                    <p
                        className="review-session-error"
                        role="alert"
                    >
                        {sessionError}
                    </p>
                )}

            </section>


            {/* 후기 제목 */}
            <section className="review-title-section">

                <input
                    type="text"
                    className="review-title-input"
                    aria-label="후기 제목"
                    placeholder="제목을 입력해주세요."
                    value={title}
                    onChange={(event) =>
                        setTitle(event.target.value)
                    }
                />

            </section>


            {/* 후기 본문 */}
            <ReviewEditor
                key={
                    isEdit
                        ? `edit-${reviewId}`
                        : `write-${concertId}`
                }
                initialContent={initialContent ?? ""}
                imageFilesRef={imageFilesRef}
                onChange={setContent}
                trackGroups={trackGroups}
                trackLabel="세트리스트"
            />


            {/* 공개 설정 */}
            <section className="review-visibility-section">

                <h3>공개 설정</h3>

                <div className="review-visibility-options">

                    <label>
                        <input
                            type="radio"
                            name="visibility"
                            checked={isPublic}
                            onChange={() => setIsPublic(true)}
                        />

                        공개
                    </label>

                    <label>
                        <input
                            type="radio"
                            name="visibility"
                            checked={!isPublic}
                            onChange={() => setIsPublic(false)}
                        />

                        비공개
                    </label>

                </div>

                <p className="review-visibility-guide">
                    {isPublic
                        ? "다른 사용자도 이 후기를 볼 수 있습니다."
                        : "나만 볼 수 있는 후기입니다."}
                </p>

            </section>

            {/* 입력값 검증 오류 */}
            {submitError && (
                <p
                    className="review-submit-error"
                    role="alert"
                >
                    {submitError}
                </p>
            )}


            {/* 하단 버튼 */}
            <div className="review-page-actions">

                <button
                    type="button"
                    className="review-cancel-button"
                    disabled={submitting}
                    onClick={() => {

                        const confirmed = window.confirm(
                            isEdit
                                ? "수정을 취소하시겠습니까?"
                                : "작성을 취소하시겠습니까?"
                        );

                        if (!confirmed) return;

                        if (isEdit) {
                            navigate(`/reviews/${reviewId}`);
                            return;
                        }

                        navigate(`/concerts/${concertId}`);
                    }}
                >
                    취소
                </button>

                <button
                    type="button"
                    className="review-submit-button"
                    onClick={submitReview}
                    disabled={submitting}
                >
                    {submitting
                        ? "저장 중..."
                        : isEdit
                            ? "수정"
                            : "등록"}
                </button>
            </div>

        </div>
    );
}