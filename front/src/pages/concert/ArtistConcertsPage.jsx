
import "./Concert.css";

import { Link, useParams } from "react-router-dom";
import { useArtistConcertsController } from "../../controllers/concert/useArtistConcertsController";

import ConcertCard from "../../components/music/ConcertCard";
import EmptyState from "../../components/EmptyState";
import Loading from "../../components/Loading";
import ErrorMessage from "../../components/ErrorMessage";


// ========================================
// 공연 유형
// ========================================

const concertTypes = [
    {
        value: "upcoming",
        label: "다가오는 공연"
    },
    {
        value: "past",
        label: "지난 공연"
    }
];


// SCR-024 아티스트별 공연 목록 화면
export default function ArtistConcertsPage() {

    // URL에서 아티스트 MBID 가져오기
    const { artistId } = useParams();


    // ========================================
    // Controller에서 데이터 가져오기
    // ========================================

    const {

        // 아티스트 정보
        artist,
        artistLoading,
        artistError,

        // 공연 목록
        concerts,

        // 공연 유형
        type,
        changeType,

        // 더보기
        hasMore,
        loadMore,

        // 조회 상태
        loading,
        pending,
        error,

        // 재시도
        retry

    } = useArtistConcertsController();


    // ========================================
    // 아티스트 기본 정보
    // ========================================

    const artistProfile = (

        <>

            <div className="music-search-image">

                {artist?.imageUrl && (

                    <img
                        src={artist.imageUrl}
                        alt={artist.name}
                    />

                )}

            </div>

            <h2>
                {artist?.name ?? "-"}
            </h2>

        </>

    );


    return (

        <div className="artist-concerts-page">

            {/* ========================================
                아티스트 상세 화면으로 돌아가기
                ======================================== */}

            <Link
                to={`/artists/${artistId}`}
                className="artist-concerts-back"
            >

                ← 아티스트 상세

            </Link>


            {/* ========================================
                아티스트 기본 정보
                ======================================== */}

            {artist?.artistId ? (

                <Link
                    to={`/artists/${artist.artistId}`}
                    className="artist-concerts-profile"
                >

                    {artistProfile}

                </Link>

            ) : (

                <div className="artist-concerts-profile">

                    {artistProfile}

                </div>

            )}


            {/* 아티스트 조회 중 */}
            {artistLoading && (

                <Loading
                    message="아티스트 정보를 조회 중입니다."
                />

            )}


            {/* 아티스트 조회 오류 */}
            {!artistLoading && artistError && (

                <ErrorMessage
                    message={artistError}
                    onRetry={retry}
                />

            )}


            {/* ========================================
                공연 목록 제목
                ======================================== */}

            <h3>공연 목록</h3>


            {/* ========================================
                공연 유형 선택
                ======================================== */}

            <div className="concert-type-tabs">

                {concertTypes.map(item => (

                    <button

                        key={item.value}

                        type="button"

                        className={
                            type === item.value
                                ? "active"
                                : ""
                        }

                        aria-pressed={
                            type === item.value
                        }

                        onClick={() =>
                            changeType(item.value)
                        }

                    >

                        {item.label}

                    </button>

                ))}

            </div>


            {/* ========================================
                아티스트별 공연 목록
                ======================================== */}

            <section className="artist-concerts-list">

                {/* 국내 및 외부 공연 목록 */}
                {concerts.map(concert => (

                    <ConcertCard

                        key={concert.concertKey}

                        concert={concert}

                    />

                ))}


                {/* 공연 조회 중 */}
                {loading && (

                    <Loading
                        message="공연 정보를 조회 중입니다."
                    />

                )}


                {/* API 연동 대기 상태 */}
                {!loading &&
                    pending &&
                    !error && (

                    <EmptyState
                        message="공연 정보를 불러올 수 없습니다."
                    />

                )}


                {/* 공연 조회 오류 */}
                {!loading && error && (

                    <ErrorMessage

                        message={error}

                        onRetry={retry}

                    />

                )}


                {/* 정상 조회 후 공연 정보 없음 */}
                {!loading &&
                    !pending &&
                    !error &&
                    concerts.length === 0 && (

                    <EmptyState

                        message={
                            type === "upcoming"
                                ? "다가오는 공연이 없습니다."
                                : "지난 공연이 없습니다."
                        }

                    />

                )}

            </section>


            {/* ========================================
                공연 목록 더보기
                ======================================== */}

            {hasMore &&
                !pending &&
                !error && (

                <div className="concert-load-more">

                    <button

                        type="button"

                        onClick={loadMore}

                        disabled={loading}

                    >

                        {loading
                            ? "조회 중..."
                            : "더보기"}

                    </button>

                </div>

            )}

        </div>

    );
}
