import "./Concert.css";
import { useConcertDetailController } from "../../controllers/concert/useConcertDetailController";

import ConcertCard from "../../components/music/ConcertCard";
import TicketCard from "../../components/concert/TicketCard";
import SetlistSection from "../../components/concert/SetlistSection";
import ConcertReviewSection from "../../components/concert/ConcertReviewSection";
import EmptyState from "../../components/EmptyState";
import Loading from "../../components/Loading";

// SCR-007 공연 상세 화면
export default function ConcertDetailPage({ mode = "detail" }) {

    // 관리자 공연 등록 및 수정 모드
    if (mode === "create" || mode === "edit") {
        return (
            <EmptyState message="관리자 공연 관리 기능을 준비 중입니다." />
        );
    }

    return <ConcertDetailView />;
}


// 공연 상세 화면
function ConcertDetailView() {

    const {
        concert,
        tickets,

        dates,
        selectedDate,
        changeDate,

        sessions,
        selectedSessionId,
        changeSession,

        setlist,
        showAll,
        hasMore,
        toggleSetlist,

        reviews,
        tab,
        setTab,
        reviewAvailable,

        isLoggedIn,
        authLoading,

        preview,
        pending,
        loading,
        error,
        retry
    } = useConcertDetailController();


    return (
        <div className="concert-detail-page">

            {/* 개발 환경 테스트 안내 */}
            {preview && (
                <p className="concert-preview-notice">
                    화면 확인용 테스트 데이터입니다.
                </p>
            )}


            {/* 1. 공연 기본 정보 */}
            <ConcertCard
                concert={concert}
                detail={true}
            />


            {/* 로딩 상태 */}
            {loading && (
                <Loading message="공연 정보를 조회 중입니다." />
            )}

            {/* 조회 오류 */}
            {!loading && error && (
                <div className="concert-load-error">

                    <p>{error}</p>

                    <button type="button" onClick={retry}>
                        다시 시도
                    </button>

                </div>
            )}


            {/* 2. 예매 정보 */}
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
                            {tickets.length === 0 && (
                                <tr>
                                    <td colSpan={4}>

                                        <EmptyState
                                            message={
                                                loading
                                                    ? "예매 정보를 조회 중입니다."
                                                    : error || pending || !concert
                                                        ? "예매 정보를 불러올 수 없습니다."
                                                        : "예매 정보가 없습니다."
                                            }
                                        />

                                    </td>
                                </tr>
                            )}


                            {/* 예매 목록 */}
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


            {/* 3. 세트리스트 */}
            <SetlistSection
                dates={dates}
                selectedDate={selectedDate}
                changeDate={changeDate}
                sessions={sessions}
                selectedSessionId={selectedSessionId}
                changeSession={changeSession}
                setlist={setlist}
                showAll={showAll}
                hasMore={hasMore}
                toggleSetlist={toggleSetlist}
            />


            {/* 4. 공연 후기 */}
            <ConcertReviewSection
                concertId={concert?.concertId ?? null}
                selectedSessionId={selectedSessionId}
                reviews={reviews}
                tab={tab}
                setTab={setTab}
                isLoggedIn={isLoggedIn}
                authLoading={authLoading}
                reviewAvailable={
                    !!concert?.concertId &&
                    reviewAvailable &&
                    !loading &&
                    !error
                }
                preview={preview}
            />

        </div>
    );
}