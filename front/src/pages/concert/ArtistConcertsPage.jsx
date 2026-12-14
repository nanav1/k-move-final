import "./Concert.css";

import { Link, useParams } from "react-router-dom";
import { useArtistConcertsController } from "../../controllers/concert/useArtistConcertsController";

import ConcertCard from "../../components/music/ConcertCard";
import EmptyState from "../../components/EmptyState";
import Loading from "../../components/Loading";

// 공연 유형
const concertTypes = [
    { value: "upcoming", label: "다가오는 공연" },
    { value: "past", label: "지난 공연" }
];


// SCR-024 아티스트별 공연 목록 화면
export default function ArtistConcertsPage() {

    // URL에서 아티스트 ID 확인
    const { artistId } = useParams();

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


    // 아티스트 기본 정보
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

            <h2>{artist?.name ?? "-"}</h2>
        </>
    );


    return (
        <div className="artist-concerts-page">

            {/* 아티스트 상세 화면으로 돌아가기 */}
            <Link
                to={`/artists/${artistId}`}
                className="artist-concerts-back"
            >
                ← 아티스트 상세
            </Link>


            {/* 아티스트 기본 정보 */}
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
                <Loading message="아티스트 정보를 조회 중입니다." />
            )}


            {/* 아티스트 조회 오류 */}
            {!artistLoading && artistError && (

                <div className="concert-load-error">

                    <p>{artistError}</p>

                    <button
                        type="button"
                        onClick={retry}
                    >
                        다시 시도
                    </button>

                </div>

            )}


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
                    <Loading message="공연 정보를 조회 중입니다." />
                )}


                {/* 공연 정보 미확인 */}
                {!loading && pending && !error && (

                    <EmptyState message="공연 정보를 불러올 수 없습니다." />

                )}


                {/* 공연 조회 오류 */}
                {!loading && error && (

                    <div className="concert-load-error">

                        <p>{error}</p>

                        <button
                            type="button"
                            onClick={retry}
                        >
                            다시 시도
                        </button>

                    </div>

                )}


                {/* 조회 성공 후 공연 정보 없음 */}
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