import "./Concert.css";

import { Link, useParams } from "react-router-dom";
import { useArtistConcertsController } from
    "../../controllers/concert/useArtistConcertsController";

import ConcertCard from "../../components/music/ConcertCard";
import EmptyState from "../../components/EmptyState";
import Loading from "../../components/Loading";
import ErrorMessage from "../../components/ErrorMessage";
import BackLink from "../../components/BackLink";


// 공연 유형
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


// 공연 국가 필터
const concertCountries = [
    {
        value: "KR",
        label: "국내 공연"
    },
    {
        value: "ALL",
        label: "전체 공연"
    }
];


// SCR-024 아티스트별 공연 목록 화면
export default function ArtistConcertsPage() {

    // URL에서 아티스트 MBID 가져오기
    const { artistId } = useParams();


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

        // 공연 국가
        countryCode,
        changeCountry,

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

            <h2>
                {artist?.name ?? "-"}
            </h2>

        </>

    );


    return (

        <div className="artist-concerts-page">

            {/* 아티스트 상세 화면으로 돌아가기 */}
            <BackLink to={`/artists/${artistId}`}>
                아티스트 상세
            </BackLink>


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


            {/* 아티스트 조회 상태 */}
            {artistLoading ? (

                <Loading
                    message="아티스트 정보를 조회 중입니다."
                />

            ) : artistError ? (

                <ErrorMessage
                    message={artistError}
                    onRetry={retry}
                />

            ) : null}

            <br/>

            {/* 공연 조회 조건 */}
            <div className="concert-toolbar">

                {/* 공연 유형 선택 */}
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
                            aria-pressed={type === item.value}
                            onClick={() =>
                                changeType(item.value)
                            }
                        >
                            {item.label}
                        </button>

                    ))}

                </div>


                {/* 지난 공연 국가 필터 */}
                {type === "past" && (

                    <select
                        className="concert-country-select"
                        aria-label="공연 국가"
                        value={countryCode}
                        onChange={event =>
                            changeCountry(event.target.value)
                        }
                    >

                        {concertCountries.map(item => (

                            <option
                                key={item.value}
                                value={item.value}
                            >
                                {item.label}
                            </option>

                        ))}

                    </select>

                )}

            </div>


            {/* 아티스트별 공연 목록 */}
            <section className="artist-concerts-list">

                {concerts.map(concert => (

                    <ConcertCard
                        key={concert.concertKey}
                        concert={concert}
                    />

                ))}


                {/* 공연 조회 상태 */}
                {loading ? (

                    <Loading
                        message="공연 정보를 조회 중입니다."
                    />

                ) : error ? (

                    <ErrorMessage
                        message={error}
                        onRetry={retry}
                    />

                ) : pending ? (

                    <EmptyState
                        message="공연 정보를 불러올 수 없습니다."
                    />

                ) : concerts.length === 0 ? (

                    <EmptyState
                        message={
                            type === "upcoming"
                                ? "다가오는 공연이 없습니다."
                                : countryCode === "KR"
                                    ? "지난 내한 공연이 없습니다."
                                    : "지난 공연이 없습니다."
                        }
                    />

                ) : null}

            </section>


            {/* 공연 목록 더보기 */}
            <div className="concert-load-more">

                <button
                    type="button"
                    onClick={loadMore}
                    disabled={
                        loading ||
                        pending ||
                        !!error ||
                        !hasMore
                    }
                >

                    {loading
                        ? "조회 중..."
                        : "더보기"}

                </button>

            </div>

        </div>

    );
}