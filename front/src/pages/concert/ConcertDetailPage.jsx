import "./Concert.css";
import { useConcertDetailController } from "../../controllers/concert/useConcertDetailController";

import ConcertCard from "../../components/music/ConcertCard";
import TicketCard from "../../components/concert/TicketCard";
import SetlistSection from "../../components/concert/SetlistSection";
import ConcertReviewSection from "../../components/concert/ConcertReviewSection";
import EmptyState from "../../components/EmptyState";

// SCR-007 공연 상세 화면
export default function ConcertDetailPage({ mode = "detail" }) {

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


    // 관리자 공연 등록 및 수정 모드
    if (mode === "create" || mode === "edit") {
        return (
            <EmptyState message="관리자 공연 관리 기능을 준비 중입니다." />
        );
    }


    // 로딩 상태
    if (loading) {
        return <EmptyState message="공연 정보를 조회 중입니다." />;
    }


    // 조회 오류
    if (error) {
        return (
            <div className="concert-load-error">

                <p>{error}</p>

                <button type="button" onClick={retry}>
                    다시 시도
                </button>

            </div>
        );
    }


    // API 연동 대기
    if (pending) {
        return <EmptyState message="공연 API 연동 준비 중입니다." />;
    }


    // 공연 정보가 없는 경우
    if (!concert) {
        return <EmptyState message="공연 정보가 없습니다." />;
    }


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


            {/* 2. 예매 정보 */}
            <section className="concert-ticket-section">

                <h3>예매 정보</h3>

                {tickets.length === 0 ? (

                    <EmptyState message="예매 정보가 없습니다." />

                ) : (

                    <div className="ticket-table-wrapper">

                        <table className="ticket-table">

                            <thead>
                                <tr>
                                    <th>예매 유형</th>
                                    <th>예매 일시</th>
                                    <th>예매처</th>
                                    <th>상태</th>
                                </tr>
                            </thead>

                            <tbody>

                                {tickets.map(ticket => (
                                    <TicketCard
                                        key={ticket.ticketId}
                                        ticket={ticket}
                                    />
                                ))}

                            </tbody>

                        </table>

                    </div>

                )}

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
                concertId={concert.concertId}
                selectedSessionId={selectedSessionId}
                reviews={reviews}
                tab={tab}
                setTab={setTab}
                isLoggedIn={isLoggedIn}
                authLoading={authLoading}
                reviewAvailable={reviewAvailable}
                preview={preview}
            />

        </div>
    );
}