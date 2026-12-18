
import { Link } from "react-router-dom";
import { ChevronRight } from "lucide-react";

import EmptyState from "../EmptyState";
import Loading from "../Loading";
import ErrorMessage from "../ErrorMessage";


// 세트리스트 컴포넌트 (SCR-007)
export default function SetlistSection({

    // 공연 날짜
    dates = [],
    selectedDate,
    changeDate,

    // 공연 회차
    sessions = [],
    selectedSessionId,
    changeSession,

    // 세트리스트 데이터
    setlist = [],

    // 조회 상태
    loading = false,
    error = "",
    retry,

    // 더보기
    showAll,
    hasMore,
    toggleSetlist,

    canResolveSongs = false,
    openSetlistSong,
    resolvingSong = null,
    songResolveError = ""

}) {

    // 선택 가능한 공연 회차
    const availableSessions = sessions.filter(session =>
        session.sessionId != null ||
        session.sessionKey != null
    );


    return (

        <section className="setlist-section">

            {/* ========================================
                1. 제목 및 날짜·회차 선택
                항상 표시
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

                        disabled={
                            availableSessions.length === 0
                        }

                        onChange={e => {

                            const session =
                                availableSessions.find(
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

                            // 공연 회차 식별자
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
                2. 세트리스트 목록
                조회 상태에 따라 내부 내용만 변경
                ======================================== */}

            <div className="setlist-list">

                {/* 조회 중 */}
                {loading ? (

                    <Loading
                        message="세트리스트를 조회 중입니다."
                    />

                ) : error ? (

                    // API 조회 실패
                    <ErrorMessage
                        message={error}
                        onRetry={retry}
                    />

                ) : dates.length === 0 ||
                    selectedSessionId == null ? (

                    // 공연 회차 정보 없음
                    <EmptyState
                        message="공연 회차 정보가 확인되지 않았습니다."
                    />

                ) : setlist.length === 0 ? (

                    // 세트리스트 미등록
                    <EmptyState
                        message="등록된 세트리스트가 없습니다."
                    />

                ) : (

                    // 정상 조회된 세트리스트
                    setlist.map(song => (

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

                                <Link to={`/songs/${song.songId}`}>
                                    <span>{song.title ?? "-"}</span>
                                    <ChevronRight size={16} />
                                </Link>

                            ) : canResolveSongs && !song.coverArtist && song.title ? (

                                <button
                                    type="button"
                                    className="setlist-song-link"
                                    disabled={resolvingSong != null}
                                    onClick={() => openSetlistSong(song)}
                                >
                                    <span>{song.title}</span>

                                    {/* {resolvingSong === song.order
                                        ? <span>조회 중...</span>
                                        : <ChevronRight size={16} />
                                    } */}
                                    <ChevronRight size={16} />
                                </button>

                            ) : (

                                <span>{song.title ?? "-"}</span>

                            )}

                        </div>

                    ))

                )}

            </div>


            {/* ========================================
                3. 세트리스트 더보기
                버튼은 항상 표시
                ======================================== */}

            <div className="setlist-more">

                <button

                    type="button"

                    onClick={toggleSetlist}

                    disabled={
                        loading ||
                        !!error ||
                        selectedSessionId == null ||
                        !hasMore
                    }

                >

                    {showAll
                        ? "세트리스트 접기"
                        : "세트리스트 더보기"}

                </button>

                {songResolveError && (
                    <p role="alert">{songResolveError}</p>
                )}
            </div>

        </section>

    );
}
