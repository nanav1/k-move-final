
import { useRef, useState } from "react";

import FullCalendar from "@fullcalendar/react";
import dayGridPlugin from "@fullcalendar/daygrid";
import interactionPlugin from "@fullcalendar/interaction";
import koLocale from "@fullcalendar/core/locales/ko";

import { Link, useNavigate } from "react-router-dom";
import { ChevronLeft, ChevronRight, Search } from "lucide-react";

import EmptyState from "../EmptyState";
import Loading from "../Loading";
import ErrorMessage from "../ErrorMessage";


// ========================================
// 공연 및 예매 상태 표시명
// ========================================

const concertStatusLabels = {
    UPCOMING: "개최 예정",
    ENDED: "종료",
    POSTPONED: "연기",
    CANCELED: "취소",
    UNKNOWN: "미확인"
};

const ticketStatusLabels = {
    UPCOMING: "예매 예정",
    ONGOING: "예매 중",
    ENDED: "예매 종료",
    CANCELED: "취소",
    UNKNOWN: "미확인"
};


// ========================================
// 캘린더 일정별 색상
// ========================================

const eventColors = {

    // 공연 일정
    concert: {
        background: "#e2f1e8",
        text: "#347a50"
    },

    // 예매 일정
    ticket: {
        background: "#e8eff8",
        text: "#3565a8"
    },

    // 관람 기록이 있는 공연
    attended: {
        background: "#f0e7fa",
        text: "#8054b3"
    }

};


// 일정 유형 및 관람 여부 확인
function getEventType(event, isLoggedIn) {

    if (event.type === "ticket") {
        return "ticket";
    }

    if (isLoggedIn && event.attended) {
        return "attended";
    }

    return "concert";
}


// 일정 상태 표시명 반환
function getStatusLabel(event) {

    const labels = event.type === "ticket"
        ? ticketStatusLabels
        : concertStatusLabels;

    return labels[event.status] ?? "미확인";
}


// SCR-001 공연 캘린더
export default function ConcertCalendar({

    events,
    changeDateRange,

    selectedDate,
    selectedEvents,
    changeSelectedDate,

    keyword,
    setKeyword,

    favoriteOnly,
    setFavoriteOnly,
    isLoggedIn,

    calendarLoading,
    calendarPending,
    calendarError,

    retry

}) {

    const navigate = useNavigate();
    const calendarRef = useRef(null);


    // 필터 표시 상태
    const [filterOpen, setFilterOpen] = useState(false);


    // 현재 표시 월
    const [currentMonth, setCurrentMonth] = useState(() => {

        const today = new Date();

        return `${today.getFullYear()}년 ${today.getMonth() + 1}월`;

    });


    // ========================================
    // 캘린더 일정 데이터 변환
    // ========================================

    const calendarEvents = events.map(event => {

        const type = getEventType(event, isLoggedIn);
        const colors = eventColors[type];

        // 연기 및 취소 일정은 제목에도 상태 표시
        const statusPrefix =
            event.status === "CANCELED"
                ? "[취소] "
                : event.status === "POSTPONED"
                    ? "[연기] "
                    : "";

        return {

            id: String(event.eventId),

            title: `${statusPrefix}${event.title ?? ""}`,

            start: event.start,

            backgroundColor: colors.background,
            borderColor: colors.background,
            textColor: colors.text,

            extendedProps: {

                concertId: event.concertId,
                sessionId: event.sessionId,
                ticketScheduleId: event.ticketScheduleId,

                type: event.type,
                artistName: event.artistName,

                status: event.status,

                attended: type === "attended"

            }

        };

    });


    // ========================================
    // 공연 상세 화면 이동
    // ========================================

    function handleEventClick(info) {

        const concertId =
            info.event.extendedProps.concertId;

        if (concertId != null) {
            navigate(`/concerts/${concertId}`);
        }

    }


    return (
        <section className="home-calendar-section">

            {/* ========================================
                캘린더 상단
                ======================================== */}

            <div className="calendar-header">

                {/* 연도 및 월 이동 */}
                <div className="calendar-month-navigation">

                    <button
                        type="button"
                        aria-label="이전 달"
                        onClick={() =>
                            calendarRef.current?.getApi().prev()
                        }
                    >
                        <ChevronLeft size={18} />
                    </button>

                    <h2>{currentMonth}</h2>

                    <button
                        type="button"
                        aria-label="다음 달"
                        onClick={() =>
                            calendarRef.current?.getApi().next()
                        }
                    >
                        <ChevronRight size={18} />
                    </button>

                </div>


                {/* 필터 버튼 */}
                <div className="calendar-filter-wrapper">

                    <button
                        type="button"
                        className="calendar-filter-button"
                        aria-expanded={filterOpen}
                        onClick={() =>
                            setFilterOpen(value => !value)
                        }
                    >
                        필터
                    </button>


                    {/* 필터 메뉴 */}
                    {filterOpen && (

                        <div className="calendar-filter-panel">

                            {/* 공연 검색 */}
                            <div className="calendar-search">

                                <Search size={16} />

                                <input
                                    type="search"
                                    placeholder="공연 검색"
                                    aria-label="공연 검색"
                                    value={keyword}
                                    onChange={e =>
                                        setKeyword(e.target.value)
                                    }
                                />

                            </div>


                            {/* 회원 전용 즐겨찾기 필터 */}
                            {isLoggedIn && (

                                <select
                                    aria-label="아티스트 필터"
                                    value={
                                        favoriteOnly
                                            ? "favorite"
                                            : "all"
                                    }
                                    onChange={e =>
                                        setFavoriteOnly(
                                            e.target.value === "favorite"
                                        )
                                    }
                                >

                                    <option value="all">
                                        전체 아티스트
                                    </option>

                                    <option value="favorite">
                                        즐겨찾기 아티스트
                                    </option>

                                </select>

                            )}


                            {/* 일정 색상 안내 */}
                            <div className="calendar-legend">

                                <span>
                                    <i className="calendar-concert-color" />
                                    공연
                                </span>

                                <span>
                                    <i className="calendar-ticket-color" />
                                    예매
                                </span>

                                {/* 로그인 회원의 관람 기록 */}
                                {isLoggedIn && (

                                    <span>
                                        <i
                                            style={{
                                                backgroundColor:
                                                    eventColors.attended.background
                                            }}
                                        />
                                        관람
                                    </span>

                                )}

                            </div>


                            <button
                                type="button"
                                className="calendar-filter-close"
                                onClick={() =>
                                    setFilterOpen(false)
                                }
                            >
                                확인
                            </button>

                        </div>

                    )}

                </div>

            </div>


            {/* ========================================
                공연 캘린더
                ======================================== */}

            <FullCalendar

                ref={calendarRef}

                plugins={[
                    dayGridPlugin,
                    interactionPlugin
                ]}

                initialView="dayGridMonth"

                locale={koLocale}

                headerToolbar={false}

                fixedWeekCount={false}

                showNonCurrentDates={false}

                height="auto"

                events={calendarEvents}

                dayMaxEvents={3}

                displayEventTime={false}

                eventDisplay="block"

                dayCellContent={info =>
                    String(info.date.getDate())
                }


                // 월 변경 및 일정 조회
                datesSet={info => {

                    const date = info.view.currentStart;

                    setCurrentMonth(
                        `${date.getFullYear()}년 ${date.getMonth() + 1}월`
                    );

                    changeDateRange(
                        info.startStr.slice(0, 10),
                        info.endStr.slice(0, 10)
                    );

                }}


                // 날짜 선택
                dateClick={info => {

                    changeSelectedDate(info.dateStr);

                }}


                // 공연 상세 화면 이동
                eventClick={handleEventClick}


                // 선택 날짜 표시
                dayCellClassNames={info => {

                    const year = info.date.getFullYear();

                    const month = String(
                        info.date.getMonth() + 1
                    ).padStart(2, "0");

                    const day = String(
                        info.date.getDate()
                    ).padStart(2, "0");

                    const date =
                        `${year}-${month}-${day}`;

                    return date === selectedDate
                        ? ["calendar-selected-date"]
                        : [];

                }}

            />


            {/* ========================================
                조회 상태
                ======================================== */}

            {calendarLoading ? (

                <Loading message="일정을 조회 중입니다." />

            ) : calendarError ? (

                <ErrorMessage
                    message={calendarError}
                    onRetry={retry}
                />

            ) : calendarPending ? (

                <p className="calendar-status-text">
                    일정 정보를 불러올 수 없습니다.
                </p>

            ) : null}


            {/* ========================================
                선택한 날짜의 일정
                ======================================== */}

            {selectedDate && (

                <section className="calendar-date-section">

                    <h3>{selectedDate} 일정</h3>

                    {!calendarLoading &&
                        !calendarPending &&
                        !calendarError && (

                        selectedEvents.length === 0 ? (

                            <EmptyState
                                message="등록된 일정이 없습니다."
                            />

                        ) : (

                            <div className="calendar-date-list">

                                {selectedEvents.map(event => {

                                    const type = getEventType(
                                        event,
                                        isLoggedIn
                                    );

                                    const colors =
                                        eventColors[type];

                                    const content = (

                                        <>

                                            {/* 일정 유형 */}
                                            <span
                                                className={
                                                    type === "ticket"
                                                        ? "calendar-ticket-label"
                                                        : "calendar-concert-label"
                                                }
                                                style={{
                                                    backgroundColor:
                                                        colors.background,
                                                    color: colors.text
                                                }}
                                            >
                                                {type === "ticket"
                                                    ? "예매"
                                                    : type === "attended"
                                                        ? "관람"
                                                        : "공연"}
                                            </span>


                                            {/* 공연명 */}
                                            <strong>
                                                {event.title ?? "-"}
                                            </strong>


                                            {/* 아티스트명 */}
                                            <span>
                                                {event.artistName || "-"}
                                            </span>


                                            {/* 일정 시작 시간 */}
                                            <span>
                                                {event.startTime
                                                    ? event.startTime.slice(0, 5)
                                                    : "시간 미등록"}
                                            </span>


                                            {/* 공연 및 예매 상태 */}
                                            <span>
                                                {getStatusLabel(event)}
                                            </span>

                                        </>

                                    );


                                    return event.concertId != null ? (

                                        <Link
                                            key={event.eventId}
                                            to={`/concerts/${event.concertId}`}
                                            className="calendar-date-item"
                                        >
                                            {content}
                                        </Link>

                                    ) : (

                                        <div
                                            key={event.eventId}
                                            className="calendar-date-item"
                                        >
                                            {content}
                                        </div>

                                    );

                                })}

                            </div>

                        )

                    )}

                </section>

            )}

        </section>
    );
}
