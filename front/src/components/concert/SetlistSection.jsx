import { Link } from "react-router-dom";
import { ChevronRight } from "lucide-react";
import EmptyState from "../EmptyState";


// 세트리스트 컴포넌트 (SCR-007)
export default function SetlistSection({
    dates,
    selectedDate,
    changeDate,
    sessions,
    selectedSessionId,
    changeSession,
    setlist,
    showAll,
    hasMore,
    toggleSetlist
}) {

    return (
        <section className="setlist-section">

            {/* 제목 및 날짜·회차 선택 */}
            <div className="setlist-section-header">

                <h3>세트리스트</h3>

                <div className="setlist-filters">

                    {/* 공연 날짜 */}
                    <select
                        aria-label="공연 날짜"
                        value={selectedDate ?? ""}
                        onChange={e => changeDate(e.target.value)}
                        disabled={dates.length === 0}
                    >

                        {dates.length === 0 && (
                            <option value="">공연 날짜</option>
                        )}

                        {dates.map(date => (
                            <option key={date} value={date}>
                                {date}
                            </option>
                        ))}

                    </select>


                    {/* 공연 회차 */}
                    <select
                        aria-label="공연 회차"
                        value={selectedSessionId ?? ""}
                        disabled={sessions.length === 0}
                        onChange={e => {

                            const session = sessions.find(item =>
                                String(item.sessionId) === e.target.value
                            );

                            if (session) {
                                changeSession(session.sessionId);
                            }
                        }}
                    >

                        {sessions.length === 0 && (
                            <option value="">공연 회차</option>
                        )}

                        {sessions.map(session => (
                            <option
                                key={session.sessionId}
                                value={session.sessionId}
                            >
                                {session.sessionNumber}회차
                                {" · "}
                                {session.concertDate?.slice(11, 16)}
                            </option>
                        ))}

                    </select>

                </div>

            </div>


            {/* 세트리스트 목록 */}
            {dates.length === 0 || selectedSessionId == null ? (

                <EmptyState message="공연 회차 정보가 확인되지 않았습니다." />

            ) : setlist.length === 0 ? (

                <EmptyState message="등록된 세트리스트가 없습니다." />

            ) : (

                <div className="setlist-list">

                    {setlist.map(song => (

                        <div
                            key={`${song.sessionId}-${song.order}`}
                            className="setlist-row"
                        >

                            {/* 연주 순서 */}
                            <span>{song.order}</span>


                            {/* 연결된 곡 상세 화면 이동 */}
                            {song.songId ? (

                                <Link to={`/songs/${song.songId}`}>

                                    <span>{song.title}</span>

                                    <ChevronRight size={16} />

                                </Link>

                            ) : (

                                <span>{song.title}</span>

                            )}

                        </div>

                    ))}

                </div>

            )}


            {/* 세트리스트 더보기 */}
            {hasMore && (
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