
import "./Concert.css";

import { useConcertDetailController } from "../../controllers/concert/useConcertDetailController";

import ConcertCard from "../../components/music/ConcertCard";
import TicketCard from "../../components/concert/TicketCard";
import SetlistSection from "../../components/concert/SetlistSection";
import ConcertReviewSection from "../../components/concert/ConcertReviewSection";

import EmptyState from "../../components/EmptyState";
import Loading from "../../components/Loading";
import ErrorMessage from "../../components/ErrorMessage";


// SCR-007 공연 상세 화면
export default function ConcertDetailPage({
    mode = "detail"
}) {

    // 관리자 공연 등록 및 수정 모드
    if (mode === "create" || mode === "edit") {

        return (
            <EmptyState
                message="관리자 공연 관리 기능을 준비 중입니다."
            />
        );

    }

    return <ConcertDetailView />;
}


// ========================================
// 공연 상세 화면
// ========================================

function ConcertDetailView() {

    const {

        // 공연 및 예매 정보
        concert,
        tickets,

        // 공연 날짜
        dates,
        selectedDate,
        changeDate,

        // 공연 회차
        sessions,
        selectedSessionId,
        changeSession,

        // 국내 및 외부 공연 식별자
        dbConcertId,
        dbSessionId,
        sessionKey,
        external,
        setlistId,

        // 세트리스트
        setlist,
        setlistLoading,
        setlistError,
        showAll,
        hasMore,
        toggleSetlist,

        // 공연 후기
        reviews,
        reviewLoading,
        reviewError,
        tab,
        setTab,
        reviewAvailable,
        endedConcert,

        // 회원 정보
        isLoggedIn,
        authLoading,

        // 조회 상태
        preview,
        pending,
        loading,
        error,
        retry

    } = useConcertDetailController();


    return (

        <div className="concert-detail-page">


            {/* ========================================
                개발 환경 테스트 안내
                ======================================== */}

            {preview && (

                <p className="concert-preview-notice">
                    화면 확인용 테스트 데이터입니다.
                </p>

            )}


            {/* ========================================
                1. 공연 기본 정보
                ======================================== */}

            <ConcertCard
                concert={concert}
                detail={true}
            />


            {/* 공연 정보 조회 중 */}
            {loading && (

                <Loading
                    message="공연 정보를 조회 중입니다."
                />

            )}


            {/* 공연 정보 조회 오류 */}
            {!loading && error && (

                <ErrorMessage
                    message={error}
                    onRetry={retry}
                />

            )}


            {/* API 연동 대기 상태 */}
            {!loading && !error && pending && (

                <EmptyState
                    message="공연 정보를 불러올 수 없습니다."
                />

            )}


            {/* ========================================
                2. 예매 정보
                ======================================== */}

            <section className="concert-ticket-section">

                <h3>예매 정보</h3>

                <div className="ticket-table-wrapper">

                    <table className="ticket-table">

                        {/* 예매 정보 표 헤더 */}
                        <thead>

                            <tr>
                                <th>예매 유형</th>
                                <th>예매 일시</th>
                                <th>예매처</th>
                                <th>상태</th>
                            </tr>

                        </thead>


                        <tbody>

                            {/* 예매 정보 없음 */}
                            {!loading &&
                                !error &&
                                !pending &&
                                concert &&
                                tickets.length === 0 && (

                                <tr>

                                    <td colSpan={4}>

                                        <EmptyState
                                            message="예매 정보가 없습니다."
                                        />

                                    </td>

                                </tr>

                            )}


                            {/* 예매 일정 목록 */}
                            {tickets.map(ticket => (

                                <TicketCard
                                    key={ticket.ticketId}
                                    ticket={ticket}
                                />

                            ))}

                        </tbody>

                    </table>

                </div>

            </section>


            {/* ========================================
                3. 세트리스트
                ======================================== */}

            {!loading &&
                !error &&
                !pending &&
                concert && (

                <SetlistSection

                    // 공연 날짜
                    dates={dates}
                    selectedDate={selectedDate}
                    changeDate={changeDate}

                    // 공연 회차
                    sessions={sessions}
                    selectedSessionId={selectedSessionId}
                    changeSession={changeSession}

                    // 세트리스트 데이터
                    setlist={setlist}

                    // 세트리스트 조회 상태
                    loading={setlistLoading}
                    error={setlistError}
                    retry={retry}

                    // 더보기
                    showAll={showAll}
                    hasMore={hasMore}
                    toggleSetlist={toggleSetlist}

                />

            )}


            {/* ========================================
                4. 공연 후기
                ======================================== */}

            {!loading &&
                !error &&
                !pending &&
                concert && (

                <ConcertReviewSection

                    // 실제 DB 식별자
                    concertId={dbConcertId}
                    selectedSessionId={dbSessionId}

                    // 외부 공연 식별자
                    external={external}
                    setlistId={setlistId}
                    sessionKey={sessionKey}

                    // 공연 후기 목록
                    reviews={reviews}

                    // 후기 탭
                    tab={tab}
                    setTab={setTab}

                    // 후기 조회 상태
                    loading={reviewLoading}
                    error={reviewError}
                    retry={retry}
                    pending={pending}

                    // 회원 인증 상태
                    isLoggedIn={isLoggedIn}
                    authLoading={authLoading}

                    // 종료 공연 확인
                    endedConcert={endedConcert}

                    // 후기 작성 가능 여부
                    reviewAvailable={reviewAvailable}

                    // 개발 환경 테스트 여부
                    preview={preview}

                />

            )}

        </div>

    );
}
