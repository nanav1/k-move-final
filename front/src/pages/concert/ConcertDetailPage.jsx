
import "./Concert.css";

import { useConcertDetailController } from "../../controllers/concert/useConcertDetailController";

import ConcertCard from "../../components/music/ConcertCard";
import TicketCard from "../../components/concert/TicketCard";
import SetlistSection from "../../components/concert/SetlistSection";
import ConcertReviewSection from "../../components/concert/ConcertReviewSection";

import EmptyState from "../../components/EmptyState";
import Loading from "../../components/Loading";
import ErrorMessage from "../../components/ErrorMessage";
import AdminConcertEditor from "../admin/AdminConcertEditor";

// SCR-007 공연 상세 화면
export default function ConcertDetailPage({
    mode = "detail"
}) {

    // 관리자 공연 등록 및 수정 모드
    if (mode === "create" || mode === "edit") {

        return <AdminConcertEditor mode={mode} />;

    }

    // 일반 사용자 공연 상세 화면
    return <ConcertDetailView />;
}



// 공연 상세 화면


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


    
    // 공연 상세 조회 상태
    

    const detailLoading =
        authLoading || loading;

    const detailUnavailable =
        !detailLoading &&
        (!!error || pending || !concert);

    const detailReady =
        !detailLoading &&
        !detailUnavailable;


    return (

        <div className="concert-detail-page">

            {/* 개발 환경 테스트 안내 */}
            {preview && (

                <p className="concert-preview-notice">
                    화면 확인용 테스트 데이터입니다.
                </p>

            )}


            {/* ========================================
                1. 공연 기본 정보
                API 조회 여부와 관계없이 표시
                ======================================== */}

            <ConcertCard
                concert={detailReady ? concert : null}
                detail={true}
            />

            {/* 외부 공연 정보 출처 */}
            {detailReady && external && concert.sourceUrl && (
                <div className="concert-source">
                    <a
                        href={concert.sourceUrl}
                        target="_blank"
                        rel="noopener noreferrer"
                    >
                        공연 및 세트리스트 정보 제공: setlist.fm
                    </a>
                </div>
            )}


            {/* 공연 정보 조회 중 */}
            {detailLoading && (

                <Loading
                    message="공연 정보를 조회 중입니다."
                />

            )}


            {/* 공연 정보 조회 실패 */}
            {detailUnavailable && (

                <ErrorMessage
                    message="공연 정보를 불러올 수 없습니다."
                    onRetry={retry}
                />

            )}


            {/* ========================================
                2. 예매 정보
                API 조회 여부와 관계없이 표시
                ======================================== */}

            <section className="concert-ticket-section">

                <h3>예매 정보</h3>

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

                            {detailLoading ? (

                                <tr>
                                    <td colSpan={4}>

                                        <Loading
                                            message="예매 정보를 조회 중입니다."
                                        />

                                    </td>
                                </tr>

                            ) : detailUnavailable ? (

                                <tr>
                                    <td colSpan={4}>

                                        <EmptyState
                                            message="예매 정보를 불러올 수 없습니다."
                                        />

                                    </td>
                                </tr>

                            ) : tickets.length === 0 ? (

                                <tr>
                                    <td colSpan={4}>

                                        <EmptyState
                                            message="등록된 예매 정보가 없습니다."
                                        />

                                    </td>
                                </tr>

                            ) : (

                                tickets.map(ticket => (

                                    <TicketCard
                                        key={ticket.ticketId}
                                        ticket={ticket}
                                    />

                                ))

                            )}

                        </tbody>

                    </table>

                </div>

            </section>


            {/* ========================================
                3. 세트리스트
                API 조회 여부와 관계없이 표시
                ======================================== */}

            <SetlistSection

                // 공연 날짜
                dates={detailReady ? dates : []}
                selectedDate={
                    detailReady ? selectedDate : ""
                }
                changeDate={changeDate}

                // 공연 회차
                sessions={detailReady ? sessions : []}
                selectedSessionId={
                    detailReady ? selectedSessionId : null
                }
                changeSession={changeSession}

                // 세트리스트 데이터
                setlist={detailReady ? setlist : []}

                // 세트리스트 조회 상태
                loading={detailLoading || setlistLoading}
                error={
                    detailUnavailable
                        ? "세트리스트 정보를 불러올 수 없습니다."
                        : setlistError
                }
                retry={retry}

                // 더보기
                showAll={detailReady && showAll}
                hasMore={detailReady && hasMore}
                toggleSetlist={toggleSetlist}

            />


            {/* ========================================
                4. 공연 후기
                API 조회 여부와 관계없이 표시
                ======================================== */}

            <ConcertReviewSection

                // 실제 DB 식별자
                concertId={
                    detailReady ? dbConcertId : null
                }
                selectedSessionId={
                    detailReady ? dbSessionId : null
                }

                // 외부 공연 식별자
                external={external}
                setlistId={setlistId}
                sessionKey={sessionKey}

                // 공연 후기 목록
                reviews={detailReady ? reviews : []}

                // 후기 탭
                tab={tab}
                setTab={setTab}

                // 후기 조회 상태
                loading={detailLoading || reviewLoading}
                error={
                    detailUnavailable
                        ? "후기 정보를 불러올 수 없습니다."
                        : reviewError
                }
                retry={retry}
                pending={pending}

                // 공연 상세 조회 상태
                detailUnavailable={detailUnavailable}

                // 회원 인증 상태
                isLoggedIn={isLoggedIn}
                authLoading={authLoading}

                // 종료 공연 확인
                endedConcert={detailReady && endedConcert}

                // 후기 작성 가능 여부
                reviewAvailable={
                    detailReady && reviewAvailable
                }

                // 개발 환경 테스트 여부
                preview={preview}

            />

        </div>

    );
}
