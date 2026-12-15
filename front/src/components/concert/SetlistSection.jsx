
import { Link } from "react-router-dom";
import { ChevronRight } from "lucide-react";

import EmptyState from "../EmptyState";
import Loading from "../Loading";
import ErrorMessage from "../ErrorMessage";


// 세트리스트 컴포넌트 (SCR-007)
export default function SetlistSection({

    // 공연 날짜
    dates,
    selectedDate,
    changeDate,

    // 공연 회차
    sessions,
    selectedSessionId,
    changeSession,

    // 세트리스트 데이터
    setlist,

    // 조회 상태
    loading = false,
    error = "",
    retry,

    // 더보기
    showAll,
    hasMore,
    toggleSetlist

}) {

    // 선택 가능한 공연 회차
    const availableSessions = sessions.filter(session =>
        session.sessionId != null ||
        session.sessionKey != null
    );


    return (

        <section className="setlist-section">

            {/* ========================================
                제목 및 날짜·회차 선택
                ======================================== */}

            <div className="setlist-section-header">

                <h3>세트리스트</h3>

                <div className="setlist-filters">

                    {/* 공연 날짜 선택 */}
                    <select
                        aria-label="공연 날짜"
                        value={selectedDate ?? ""}
                        onChange={e =>
                            changeDate(e.target.value)
                        }
                        disabled={dates.length === 0}
                    >

                        {dates.length === 0 && (

                            <option value="">
                                공연 날짜
                            </option>

                        )}

                        {dates.map(date => (

                            <option
                                key={date}
                                value={date}
                            >
                                {date}
                            </option>

                        ))}

                    </select>


                    {/* 공연 회차 선택 */}
                    <select
                        aria-label="공연 회차"
                        value={selectedSessionId ?? ""}
                        disabled={availableSessions.length === 0}
                        onChange={e => {

                            const session = availableSessions.find(
                                item =>
                                    String(
                                        item.sessionId ??
                                        item.sessionKey
                                    ) === e.target.value
                            );

                            if (session) {

                                changeSession(
                                    session.sessionId ??
                                    session.sessionKey
                                );

                            }

                        }}
                    >

                        {availableSessions.length === 0 && (

                            <option value="">
                                공연 회차
                            </option>

                        )}


                        {availableSessions.map(session => {

                            // 국내 및 외부 공연 회차 식별자
                            const sessionId =
                                session.sessionId ??
                                session.sessionKey;


                            // 공연 시작 시간
                            const startTime =
                                session.startTime?.slice(0, 5) ||
                                session.concertDate?.slice(11, 16) ||
                                null;


                            return (

                                <option
                                    key={sessionId}
                                    value={sessionId}
                                >

                                    {session.sessionNumber != null
                                        ? `${session.sessionNumber}회차`
                                        : "공연 회차"}

                                    {" · "}

                                    {startTime ?? "시간 미등록"}

                                </option>

                            );

                        })}

                    </select>

                </div>

            </div>


            {/* ========================================
                세트리스트 조회 상태 및 목록
                ======================================== */}

            {dates.length === 0 ||
                selectedSessionId == null ? (

                <EmptyState
                    message="공연 회차 정보가 확인되지 않았습니다."
                />

            ) : loading ? (

                <Loading
                    message="세트리스트를 조회 중입니다."
                />

            ) : error ? (

                <ErrorMessage
                    message={error}
                    onRetry={retry}
                />

            ) : setlist.length === 0 ? (

                <EmptyState
                    message="등록된 세트리스트가 없습니다."
                />

            ) : (

                <div className="setlist-list">

                    {setlist.map(song => (

                        <div
                            key={
                                song.itemId ??
                                song.setlistTrackId ??
                                `${song.sessionKey ??
                                    song.sessionId}-${song.order}`
                            }
                            className="setlist-row"
                        >

                            {/* 실제 연주 순서 */}
                            <span>
                                {song.order}
                            </span>


                            {/* 연결된 곡 상세 화면 이동 */}
                            {song.songId ? (

                                <Link
                                    to={`/songs/${song.songId}`}
                                >

                                    <span>
                                        {song.title ?? "-"}
                                    </span>

                                    <ChevronRight size={16} />

                                </Link>

                            ) : (

                                // MusicBrainz 미연결 곡
                                <span>
                                    {song.title ?? "-"}
                                </span>

                            )}

                        </div>

                    ))}

                </div>

            )}


            {/* ========================================
                세트리스트 더보기
                ======================================== */}

            {!loading &&
                !error &&
                selectedSessionId != null &&
                hasMore && (

                <div className="setlist-more">

                    <button
                        type="button"
                        onClick={toggleSetlist}
                    >

                        {showAll
                            ? "세트리스트 접기"
                            : "세트리스트 더보기"}

                    </button>

                </div>

            )}

        </section>

    );
}
