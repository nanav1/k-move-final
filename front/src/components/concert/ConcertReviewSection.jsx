
import { Link, useLocation } from "react-router-dom";

import ReviewCard from "../music/ReviewCard";
import EmptyState from "../EmptyState";
import Loading from "../Loading";
import ErrorMessage from "../ErrorMessage";


// 공연 후기 영역 (SCR-007)
export default function ConcertReviewSection({

    // 공연 및 회차 식별자
    concertId,
    selectedSessionId,

    // 외부 공연 여부
    external = false,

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

    const location = useLocation();


    // ========================================
    // 후기 작성 화면 경로
    // ========================================

    const writePath =
        `/reviews/concert/write?concertId=${concertId}&sessionId=${selectedSessionId}`;


    // ========================================
    // 후기 작성 가능 여부
    // ========================================

    const canWrite =
        concertId != null &&
        selectedSessionId != null &&
        reviewAvailable &&
        !authLoading &&
        !preview &&
        !pending &&
        !detailUnavailable;


    return (

        <section className="concert-review-section">

            {/* ========================================
                1. 제목 및 후기 작성 버튼
                항상 표시
                ======================================== */}

            <div className="review-section-header">

                <h3>공연 후기</h3>

                {canWrite ? (

                    <Link

                        to={
                            isLoggedIn
                                ? writePath
                                : "/login"
                        }

                        state={
                            isLoggedIn
                                ? undefined
                                : { from: location }
                        }

                        className="review-write-button"

                    >

                        + 후기 작성

                    </Link>

                ) : (

                    <button

                        type="button"

                        className="review-write-button"

                        disabled

                    >

                        + 후기 작성

                    </button>

                )}

            </div>


            {/* ========================================
                2. 후기 조회 탭
                항상 표시
                ======================================== */}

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


            {/* ========================================
                3. 후기 작성 제한 안내
                공연 정보 확인 후 표시
                ======================================== */}

            {!authLoading &&
                !loading &&
                !detailUnavailable &&
                !pending &&
                !preview &&
                !reviewAvailable && (

                <p className="concert-review-notice">

                    {external && concertId == null

                        ? "외부 공연의 후기 작성 기능은 준비 중입니다."

                        : "종료가 확인된 공연 회차만 후기를 작성할 수 있습니다."}

                </p>

            )}


            {/* ========================================
                4. 후기 목록
                UI 유지 및 내부 데이터만 변경
                ======================================== */}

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
