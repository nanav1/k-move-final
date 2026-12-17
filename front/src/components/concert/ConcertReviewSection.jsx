
import ReviewCard from "../music/ReviewCard";
import EmptyState from "../EmptyState";
import Loading from "../Loading";
import ErrorMessage from "../ErrorMessage";


// 공연 후기 영역 (SCR-007)
export default function ConcertReviewSection({

    // 공연 후기 목록
    reviews = [],

    // 후기 탭
    tab,
    setTab,

    // 회원 인증 상태
    isLoggedIn,
    authLoading,

    // 공연 종료 및 후기 작성 가능 여부
    endedConcert = false,
    reviewAvailable,

    // 외부 공연 등록 및 후기 작성
    importing = false,
    importError = "",
    writeReview,

    // 조회 상태
    loading = false,
    error = "",
    retry,
    pending = false,

    // 공연 상세 조회 실패 여부
    detailUnavailable = false,

    // 개발 환경 테스트 여부
    preview = false

}) {


    // 후기 작성 버튼 활성화 여부
    const canWrite =
        reviewAvailable &&
        !authLoading &&
        !preview &&
        !pending &&
        !detailUnavailable &&
        !importing &&
        typeof writeReview === "function";


    return (

        <section className="concert-review-section">

            {/* 1. 제목 및 후기 작성 버튼 */}

            <div className="review-section-header">

                <h3>공연 후기</h3>

                <button

                    type="button"

                    className="review-write-button"

                    disabled={!canWrite}

                    aria-busy={importing}

                    onClick={writeReview}

                >

                    {importing
                        ? "공연 정보 등록 중..."
                        : "+ 후기 작성"}

                </button>

            </div>


            {/* 외부 공연 등록 실패 안내 */}
            {importError && (

                <p
                    className="concert-import-error"
                    role="alert"
                >

                    {importError}

                </p>

            )}


            {/* 2. 후기 조회 탭 */}

            <div className="review-tabs">

                {/* 나의 후기 */}
                <button

                    type="button"

                    className={
                        tab === "mine" ? "active" : ""
                    }

                    aria-pressed={tab === "mine"}

                    onClick={() => setTab("mine")}

                >

                    나의 후기

                </button>


                {/* 다른 사용자의 공개 후기 */}
                <button

                    type="button"

                    className={
                        tab === "others" ? "active" : ""
                    }

                    aria-pressed={tab === "others"}

                    onClick={() => setTab("others")}

                >

                    다른 사용자의 후기

                </button>

            </div>


            {/* 3. 후기 작성 제한 안내 */}

            {!authLoading &&
                !loading &&
                !detailUnavailable &&
                !pending &&
                !preview &&
                !reviewAvailable && (

                <p className="concert-review-notice">

                    후기를 작성할 수 있는 공연 회차가 없습니다.

                </p>

            )}


            {/* 4. 후기 목록 */}

            <div className="review-list">

                {/* 회원 인증 확인 */}
                {authLoading ? (

                    <Loading
                        message="회원 정보를 확인 중입니다."
                    />

                ) : tab === "mine" && !isLoggedIn ? (

                    // 비회원의 나의 후기 조회
                    <EmptyState
                        message="로그인 후 확인할 수 있습니다."
                    />

                ) : detailUnavailable ? (

                    // 공연 상세 API 조회 실패
                    <ErrorMessage
                        message="후기 정보를 불러올 수 없습니다."
                        onRetry={retry}
                    />

                ) : pending ? (

                    // API 연동 대기
                    <EmptyState
                        message="후기 정보를 불러올 수 없습니다."
                    />

                ) : loading ? (

                    // 후기 조회 중
                    <Loading
                        message="공연 후기를 조회 중입니다."
                    />

                ) : error ? (

                    // 후기 API 조회 실패
                    <ErrorMessage
                        message={error}
                        onRetry={retry}
                    />

                ) : preview ? (

                    // 개발 환경 테스트 데이터
                    <EmptyState
                        message="화면 확인용 테스트 공연입니다."
                    />

                ) : !endedConcert ? (

                    // 종료되지 않은 공연
                    <EmptyState
                        message="종료된 공연의 후기를 조회할 수 있습니다."
                    />

                ) : reviews.length === 0 ? (

                    // 정상 조회 후 후기 없음
                    <EmptyState

                        message={
                            tab === "mine"
                                ? "작성한 후기가 없습니다."
                                : "등록된 공개 후기가 없습니다."
                        }

                    />

                ) : (

                    // 정상 조회된 후기 목록
                    reviews.map(review => (

                        <ReviewCard

                            key={review.reviewId}

                            review={review}

                            mine={tab === "mine"}

                            concert={true}

                        />

                    ))

                )}

            </div>

        </section>

    );
}
