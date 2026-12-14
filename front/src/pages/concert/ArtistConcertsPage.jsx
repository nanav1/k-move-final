import "./Concert.css";
import { Link } from "react-router-dom";
import { useArtistConcertsController } from "../../controllers/concert/useArtistConcertsController";

import ConcertCard from "../../components/music/ConcertCard";
import EmptyState from "../../components/EmptyState";


// 공연 유형
const concertTypes = [
    { value: "upcoming", label: "다가오는 공연" },
    { value: "past", label: "지난 공연" }
];


// SCR-024 아티스트별 공연 목록 화면
export default function ArtistConcertsPage() {

    const {
        artist,
        artistLoading,
        artistError,

        concerts,
        type,
        changeType,

        hasMore,
        loadMore,

        loading,
        pending,
        error,
        retry
    } = useArtistConcertsController();


    // 아티스트 정보 조회 중
    if (artistLoading) {
        return (
            <EmptyState message="아티스트 정보를 조회 중입니다." />
        );
    }


    // 아티스트 조회 오류
    if (artistError) {
        return (
            <div className="concert-load-error">

                <p>{artistError}</p>

                <button type="button" onClick={retry}>
                    다시 시도
                </button>

            </div>
        );
    }


    // 아티스트 정보 없음
    if (!artist) {
        return (
            <EmptyState message="아티스트 정보가 없습니다." />
        );
    }


    return (
        <div className="artist-concerts-page">

            {/* 아티스트 상세 화면으로 돌아가기 */}
            <Link
                to={`/artists/${artist.artistId}`}
                className="artist-concerts-back"
            >
                ← 아티스트 상세
            </Link>


            {/* 아티스트 기본 정보 */}
            <Link
                to={`/artists/${artist.artistId}`}
                className="artist-concerts-profile"
            >

                <div className="music-search-image">

                    {artist.imageUrl && (
                        <img
                            src={artist.imageUrl}
                            alt={artist.name}
                        />
                    )}

                </div>

                <h2>{artist.name}</h2>

            </Link>


            {/* 공연 목록 제목 */}
            <h3>공연 목록</h3>


            {/* 공연 유형 탭 */}
            <div className="concert-type-tabs">

                {concertTypes.map(item => (
                    <button
                        key={item.value}
                        type="button"
                        className={
                            type === item.value ? "active" : ""
                        }
                        onClick={() => changeType(item.value)}
                    >
                        {item.label}
                    </button>
                ))}

            </div>


            {/* 공연 목록 */}
            <section className="artist-concerts-list">

                {concerts.map(concert => (
                    <ConcertCard
                        key={concert.concertId}
                        concert={concert}
                    />
                ))}


                {/* 공연 조회 중 */}
                {loading && (
                    <EmptyState message="공연 정보를 조회 중입니다." />
                )}


                {/* API 연동 대기 */}
                {!loading && pending && (
                    <EmptyState message="공연 API 연동 준비 중입니다." />
                )}


                {/* 공연 조회 오류 */}
                {!loading && error && (
                    <div className="concert-load-error">

                        <p>{error}</p>

                        <button type="button" onClick={retry}>
                            다시 시도
                        </button>

                    </div>
                )}


                {/* 공연 정보 없음 */}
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


            {/* 더보기 */}
            {hasMore && !pending && !error && (
                <div className="concert-load-more">

                    <button
                        type="button"
                        onClick={loadMore}
                        disabled={loading}
                    >
                        {loading ? "조회 중..." : "더보기"}
                    </button>

                </div>
            )}

        </div>
    );
}