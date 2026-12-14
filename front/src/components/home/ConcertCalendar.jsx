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


    // 캘린더 일정 데이터
    const calendarEvents = events.map(event => ({

        id: String(event.eventId),

        title: event.title,
        start: event.start,

        backgroundColor:
            event.type === "ticket" ? "#e8eff8" : "#e2f1e8",

        borderColor:
            event.type === "ticket" ? "#e8eff8" : "#e2f1e8",

        textColor:
            event.type === "ticket" ? "#3565a8" : "#347a50",

        extendedProps: {
            concertId: event.concertId,
            type: event.type,
            artistName: event.artistName
        }

    }));


    // 공연 상세 화면 이동
    function handleEventClick(info) {

        const concertId =
            info.event.extendedProps.concertId;

        if (concertId) {
            navigate(`/concerts/${concertId}`);
        }
    }


    return (
        <section className="home-calendar-section">

            {/* 캘린더 상단 */}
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
                        onClick={() => setFilterOpen(value => !value)}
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
                                        favoriteOnly ? "favorite" : "all"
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

                            </div>


                            <button
                                type="button"
                                className="calendar-filter-close"
                                onClick={() => setFilterOpen(false)}
                            >
                                확인
                            </button>

                        </div>

                    )}

                </div>

            </div>


            {/* 공연 캘린더 */}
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

                    const date = `${year}-${month}-${day}`;

                    return date === selectedDate
                        ? ["calendar-selected-date"]
                        : [];

                }}

            />


            {/* 조회 상태 */}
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


            {/* 선택한 날짜의 일정 */}
            {selectedDate && (

                <section className="calendar-date-section">

                    <h3>{selectedDate} 일정</h3>

                    {!calendarLoading &&
                        !calendarPending &&
                        !calendarError && (

                        selectedEvents.length === 0 ? (

                            <EmptyState message="등록된 일정이 없습니다." />

                        ) : (

                            <div className="calendar-date-list">

                                {selectedEvents.map(event => {

                                    const content = (
                                        <>
                                            <span
                                                className={
                                                    event.type === "ticket"
                                                        ? "calendar-ticket-label"
                                                        : "calendar-concert-label"
                                                }
                                            >
                                                {event.type === "ticket"
                                                    ? "예매"
                                                    : "공연"}
                                            </span>

                                            <strong>{event.title}</strong>

                                            <span>
                                                {event.artistName ?? "-"}
                                            </span>
                                        </>
                                    );

                                    return event.concertId ? (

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