import { useNavigate } from "react-router-dom";

import { useMusicReviewController } from
    "../../controllers/review/useMusicReviewController";

import AlbumCard from "../../components/music/AlbumCard";
import SongCard from "../../components/music/SongCard";
import ReviewEditor from "../../components/review/ReviewEditor";

import Loading from "../../components/Loading";
import ErrorMessage from "../../components/ErrorMessage";
import EmptyState from "../../components/EmptyState";

import "./ReviewWritePage.css";


// SCR-009 음악 감상 작성 화면
export default function MusicReviewEditor() {

    const navigate = useNavigate();

    const {
        id,
        isAlbum,
        isSong,

        reviewId,
        isEdit,
        initialContent,

        album,
        song,
        tracks,
        trackGroups,

        title,
        setTitle,
        setContent,
        isPublic,
        setIsPublic,

        submitError,
        submitReview,

        submitting,

        imageFilesRef,

        loading,
        error,
        retry,

        type,

    } = useMusicReviewController();


    // 로딩 상태
    if (loading) {
        return (
            <Loading message="음악 정보를 조회 중입니다." />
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


    // 감상 대상 정보 없음
    if (
        (!isAlbum && !isSong) ||
        (isAlbum && !album) ||
        (isSong && !song)
    ) {
        return (
            <EmptyState message="음악 정보가 없습니다." />
        );
    }


    return (
        <div className="review-write-page">

            {/* 화면 제목 */}
            <h2 className="review-page-title">
                {isAlbum ? "앨범 감상" : "곡 감상"}
                {isEdit ? " 수정" : " 작성"}
            </h2>


            {/* 1. 음악 기본 정보 */}
            

            {isAlbum && (
                <AlbumCard
                    album={album}
                    detail={true}
                    trackCount={
                        album.trackCount ?? tracks.length
                    }
                />
            )}

            {isSong && (
                <SongCard
                    song={song}
                    detail={true}
                />
            )}


            {/* 2. 감상 제목 */}

            <section className="review-title-section">

                <input
                    type="text"
                    className="review-title-input"
                    aria-label="감상 제목"
                    placeholder="제목을 입력해주세요."
                    value={title}
                    onChange={(event) =>
                        setTitle(event.target.value)
                    }
                />

            </section>


            {/* 3. 감상 본문 */}
        
            <ReviewEditor
                key={isEdit ? reviewId : `${type}-${id}`}
                initialContent={initialContent ?? ""}
                imageFilesRef={imageFilesRef}
                onChange={setContent}
                trackGroups={trackGroups}
                trackLabel="수록곡"
            />


            {/* 4. 공개 설정 */}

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
                        ? "다른 사용자도 이 감상을 볼 수 있습니다."
                        : "나만 볼 수 있는 감상입니다."}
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


            {/* 5. 하단 버튼 */}
            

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

                        navigate(
                            isAlbum
                                ? `/albums/${id}`
                                : `/songs/${id}`
                        );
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