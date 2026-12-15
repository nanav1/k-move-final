
import "./Music.css";
import { Link } from "react-router-dom";
import { useArtistDetailController } from "../../controllers/music/useArtistDetailController";

import ArtistCard from "../../components/music/ArtistCard";
import ConcertCard from "../../components/music/ConcertCard";
import AlbumCard from "../../components/music/AlbumCard";

import EmptyState from "../../components/EmptyState";
import Loading from "../../components/Loading";
import ErrorMessage from "../../components/ErrorMessage";


// SCR-003 아티스트 상세 화면
export default function ArtistDetailPage() {

    // ========================================
    // Controller에서 데이터 가져오기
    // ========================================

    const {
        artist,

        upcomingConcerts,
        pastConcerts,

        recentAlbums,

        concertLoading,
        concertError,

        loading,
        error,

        retry

    } = useArtistDetailController();


    return (

        <div className="artist-detail-page">

            {/* ========================================
                1. 아티스트 기본 정보
                ======================================== */}

            <ArtistCard
                artist={artist}
                detail={true}
            />


            {/* 아티스트 로딩 상태 */}
            {loading && (

                <Loading
                    message="아티스트 정보를 조회 중입니다."
                />

            )}


            {/* 아티스트 조회 오류 */}
            {!loading && error && (

                <ErrorMessage
                    message={error}
                    onRetry={retry}
                />

            )}


            {/* ========================================
                2. 공연 영역
                ======================================== */}

            <section className="artist-detail-section">

                <div className="artist-section-header">

                    <h3>공연</h3>


                    {/* 아티스트별 전체 공연 목록 이동 */}
                    {artist?.artistId ? (

                        <Link
                            to={`/artists/${artist.artistId}/concerts`}
                        >

                            전체 공연 보기

                        </Link>

                    ) : (

                        <span>
                            전체 공연 보기
                        </span>

                    )}

                </div>


                {/* 공연 로딩 상태 */}
                {concertLoading && (

                    <Loading
                        message="공연 정보를 조회 중입니다."
                    />

                )}


                {/* 공연 조회 오류 */}
                {!concertLoading && concertError && (

                    <ErrorMessage
                        message={concertError}
                        onRetry={retry}
                    />

                )}


                {/* 공연 조회 성공 */}
                {!concertLoading && !concertError && (

                    <div className="artist-concert-grid">

                        {/* ========================================
                            다가오는 공연
                            ======================================== */}

                        <div className="artist-concert-section">

                            <h4>다가오는 공연</h4>


                            {/* 예정 공연 없음 */}
                            {upcomingConcerts.length === 0 && (

                                <EmptyState
                                    message="다가오는 공연이 없습니다."
                                />

                            )}


                            {/* 예정 공연 목록 */}
                            {upcomingConcerts.map(concert => (

                                <ConcertCard

                                    key={
                                        concert.concertKey ??
                                        concert.concertId
                                    }

                                    concert={concert}

                                />

                            ))}

                        </div>


                        {/* ========================================
                            지난 공연
                            ======================================== */}

                        <div className="artist-concert-section">

                            <h4>지난 공연</h4>


                            {/* 지난 공연 없음 */}
                            {pastConcerts.length === 0 && (

                                <EmptyState
                                    message="지난 공연이 없습니다."
                                />

                            )}


                            {/* 국내 및 외부 공연 목록 */}
                            {pastConcerts.map(concert => (

                                <ConcertCard

                                    key={
                                        concert.concertKey ??
                                        concert.setlistId ??
                                        concert.concertId
                                    }

                                    concert={concert}

                                />

                            ))}

                        </div>

                    </div>

                )}

            </section>


            {/* ========================================
                3. 최근 발매 앨범
                ======================================== */}

            <section className="artist-detail-section">

                <div className="artist-section-header">

                    <h3>최근 발매 앨범</h3>


                    {/* 아티스트별 전체 앨범 목록 이동 */}
                    {artist?.artistId ? (

                        <Link
                            to={`/artists/${artist.artistId}/albums`}
                        >

                            전체 앨범 보기

                        </Link>

                    ) : (

                        <span>
                            전체 앨범 보기
                        </span>

                    )}

                </div>


                {/* 앨범 정보 없음 */}
                {!loading &&
                    !error &&
                    artist &&
                    recentAlbums.length === 0 && (

                    <EmptyState
                        message="발매 앨범이 없습니다."
                    />

                )}


                {/* 최근 발매 앨범 목록 */}
                {!loading && !error && (

                    <div className="artist-album-grid">

                        {recentAlbums.map(album => (

                            <AlbumCard

                                key={album.albumId}

                                album={album}

                                grid={true}

                            />

                        ))}

                    </div>

                )}

            </section>

        </div>

    );
}
