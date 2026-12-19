import "./Home.css";

import { Link } from "react-router-dom";
import { useHomeController } from "../../controllers/home/useHomeController";

import ConcertCalendar from "../../components/home/ConcertCalendar";
import TicketCard from "../../components/concert/TicketCard";
import ConcertCard from "../../components/music/ConcertCard";
import ReviewCard from "../../components/music/ReviewCard";

import EmptyState from "../../components/EmptyState";
import Loading from "../../components/Loading";
import ErrorMessage from "../../components/ErrorMessage";


// SCR-001 메인 화면
export default function HomePage() {

    const {
        isLoggedIn,
        authLoading,

        events,
        changeDateRange,

        selectedDate,
        selectedEvents,
        changeSelectedDate,

        keyword,
        setKeyword,

        calendarLoading,
        calendarPending,
        calendarError,

        upcomingTickets,
        upcomingConcerts,
        recentReviews,

        summaryLoading,
        summaryPending,
        summaryError,

        retry

    } = useHomeController();


    return (
        <div className="home-page">

            {/* ========================================
                상단 영역
                ======================================== */}

            <div className="home-main-grid">

                {/* 1. 공연 캘린더 */}
                <ConcertCalendar
                    events={events}
                    changeDateRange={changeDateRange}

                    selectedDate={selectedDate}
                    selectedEvents={selectedEvents}
                    changeSelectedDate={changeSelectedDate}

                    keyword={keyword}
                    setKeyword={setKeyword}

                    isLoggedIn={isLoggedIn}

                    calendarLoading={calendarLoading}
                    calendarPending={calendarPending}
                    calendarError={calendarError}

                    retry={retry}
                />


                {/* 오른쪽 일정 영역 */}
                <aside className="home-schedule-area">

                    {/* 2. 다가오는 예매 */}
                    <section className="home-schedule-section">

                        <h3>다가오는 예매</h3>

                        <div className="home-schedule-list">

                            {summaryLoading ? (

                                <Loading message="예매 정보를 조회 중입니다." />

                            ) : summaryError ? (

                                <ErrorMessage
                                    message={summaryError}
                                    onRetry={retry}
                                />

                            ) : summaryPending ? (

                                <EmptyState message="예매 정보를 불러올 수 없습니다." />

                            ) : upcomingTickets.length === 0 ? (

                                <EmptyState message={isLoggedIn
                                    ? "즐겨찾기 아티스트의 다가오는 예매가 없습니다."
                                    : "다가오는 예매가 없습니다."}
                                />

                            ) : (

                                upcomingTickets.map(ticket => (
                                    <TicketCard
                                        key={ticket.ticketId}
                                        ticket={ticket}
                                        home={true}
                                    />
                                ))

                            )}

                        </div>

                    </section>


                    {/* 3. 다가오는 공연 */}
                    <section className="home-schedule-section">

                        <h3>다가오는 공연</h3>

                        <div className="home-schedule-list">

                            {summaryLoading ? (

                                <Loading message="공연 정보를 조회 중입니다." />

                            ) : summaryError ? (

                                <ErrorMessage
                                    message={summaryError}
                                    onRetry={retry}
                                />

                            ) : summaryPending ? (

                                <EmptyState message="공연 정보를 불러올 수 없습니다." />

                            ) : upcomingConcerts.length === 0 ? (

                                <EmptyState message={isLoggedIn
                                    ? "즐겨찾기 아티스트의 다가오는 공연이 없습니다."
                                    : "다가오는 공연이 없습니다."}
                                />

                            ) : (

                                upcomingConcerts.map(concert => (
                                    <ConcertCard
                                        key={concert.concertId}
                                        concert={concert}
                                        home={true}
                                    />
                                ))

                            )}

                        </div>

                    </section>

                </aside>

            </div>


            {/* ========================================
                하단 영역
                ======================================== */}

            {/* 4. 나의 최근 후기 */}
            <section className="home-recent-section">

                <div className="home-recent-header">

                    <h3>나의 최근 후기</h3>

                    {/* 로그인 회원만 마이페이지 이동 */}
                    {!authLoading && isLoggedIn && (
                        <Link
                            to="/mypage"
                            className="home-mypage-link"
                        >
                            마이페이지 →
                        </Link>
                    )}

                </div>


                {/* 회원 인증 상태 */}
                {authLoading ? (

                    <Loading message="회원 정보를 확인 중입니다." />

                ) : !isLoggedIn ? (

                    <EmptyState message="로그인 후 확인할 수 있습니다." />

                ) : summaryLoading ? (

                    <Loading message="후기를 조회 중입니다." />

                ) : summaryError ? (

                    <ErrorMessage
                        message={summaryError}
                        onRetry={retry}
                    />

                ) : summaryPending ? (

                    <EmptyState message="후기 정보를 불러올 수 없습니다." />

                ) : recentReviews.length === 0 ? (

                    <EmptyState message="작성한 후기가 없습니다." />

                ) : (

                    <div className="home-recent-list">

                        {recentReviews.map(review => (
                            <ReviewCard
                                key={review.reviewId}
                                review={review}
                                home={true}
                            />
                        ))}

                    </div>

                )}

            </section>

        </div>
    );
}
