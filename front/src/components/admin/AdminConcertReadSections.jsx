
import {
    useAdminConcertReadController
} from "../../controllers/admin/useAdminConcertReadController";

import SetlistSection from "../concert/SetlistSection";
import ReviewCard from "../music/ReviewCard";

import Loading from "../Loading";
import ErrorMessage from "../ErrorMessage";
import EmptyState from "../EmptyState";


// ========================================
// SCR-007 관리자 공연 세트리스트 및 공개 후기
// ========================================

export default function AdminConcertReadSections({

    data

}) {

    const {

        // 공연 날짜 및 회차
        dates,
        selectedDate,
        sessions,
        selectedSessionId,
        changeDate,
        changeSession,

        // 세트리스트
        setlist,
        setlistLoading,
        setlistError,
        loadSetlist,

        // 공개 후기
        reviews,
        reviewLoading,
        reviewError,
        reviewPartial,
        loadReviews

    } = useAdminConcertReadController(data);


    return (

        <>

            {/* ========================================
                1. 회차별 세트리스트 조회
                기존 공용 컴포넌트 재사용
            ======================================== */}

            <SetlistSection

                dates={dates}

                selectedDate={selectedDate}

                sessions={sessions}

                selectedSessionId={selectedSessionId}

                changeDate={changeDate}

                changeSession={changeSession}

                setlist={setlist}

                loading={setlistLoading}

                error={setlistError}

                retry={loadSetlist}

                showAll={true}

                hasMore={false}

            />


            {/* ========================================
                2. 공개 공연 후기 조회
                관리자 읽기 전용
            ======================================== */}

            <section className="concert-review-section">

                <div className="review-section-header">

                    <h3>공연 후기</h3>

                </div>


                <p className="concert-review-notice">

                    공개된 공연 후기만 조회할 수 있습니다.

                </p>


                {/* 일부 후기 조회 실패 안내 */}

                {reviewPartial && (

                    <p
                        className="concert-review-notice"
                        role="status"
                    >

                        일부 후기 정보를 불러오지 못했습니다.

                        현재 조회 가능한 후기만 표시합니다.

                    </p>

                )}


                {/* ========================================
                    3. 공개 후기 목록
                ======================================== */}

                <div className="review-list">

                    {reviewLoading ? (

                        <Loading

                            message="공연 후기를 조회 중입니다."

                        />

                    ) : reviewError ? (

                        <ErrorMessage

                            message={reviewError}

                            onRetry={loadReviews}

                        />

                    ) : reviews.length === 0 ? (

                        <EmptyState

                            message={

                                reviewPartial

                                    ? "현재 조회 가능한 후기가 없습니다."

                                    : "등록된 공개 후기가 없습니다."

                            }

                        />

                    ) : (

                        reviews.map(review => (

                            <ReviewCard

                                key={review.reviewId}

                                review={review}

                                mine={false}

                                concert={true}

                            />

                        ))

                    )}

                </div>

            </section>

        </>

    );
}
