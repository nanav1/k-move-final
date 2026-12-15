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

    const {
        artist,
        artistLoading,
        artistError,
        retryArtist,

        upcomingConcerts,
        upcomingLoading,
        upcomingError,
        retryUpcoming,

        pastConcerts,
        pastLoading,
        pastError,
        retryPast,

        recentAlbums,
        albumLoading,
        albumError,
        retryAlbums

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

            {/* 아티스트 조회 상태 */}
            {artistLoading ? (

                <Loading
                    message="아티스트 정보를 조회 중입니다."
                />

            ) : artistError ? (

                <ErrorMessage
                    message={artistError}
                    onRetry={retryArtist}
                />

            ) : null}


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

                        <span>전체 공연 보기</span>

                    )}

                </div>

                <div className="artist-concert-grid">

                    {/* ========================================
                        다가오는 공연
                        ======================================== */}

                    <div className="artist-concert-section">

                        <h4>다가오는 공연</h4>

                        {upcomingLoading ? (

                            <Loading
                                message="공연 정보를 조회 중입니다."
                            />

                        ) : upcomingError ? (

                            <ErrorMessage
                                message="다가오는 공연 정보를 불러올 수 없습니다."
                                onRetry={retryUpcoming}
                            />

                        ) : upcomingConcerts.length === 0 ? (

                            <EmptyState
                                message="다가오는 공연이 없습니다."
                            />

                        ) : (

                            upcomingConcerts.map(concert => (

                                <ConcertCard
                                    key={
                                        concert.concertKey ??
                                        concert.concertId
                                    }
                                    concert={concert}
                                />

                            ))

                        )}

                    </div>


                    {/* ========================================
                        지난 공연
                        ======================================== */}

                    <div className="artist-concert-section">

                        <h4>지난 공연</h4>

                        {pastLoading ? (

                            <Loading
                                message="공연 정보를 조회 중입니다."
                            />

                        ) : pastError ? (

                            <ErrorMessage
                                message="지난 공연 정보를 불러올 수 없습니다."
                                onRetry={retryPast}
                            />

                        ) : pastConcerts.length === 0 ? (

                            <EmptyState
                                message="지난 공연이 없습니다."
                            />

                        ) : (

                            pastConcerts.map(concert => (

                                <ConcertCard
                                    key={
                                        concert.concertKey ??
                                        concert.setlistId ??
                                        concert.concertId
                                    }
                                    concert={concert}
                                />

                            ))

                        )}

                    </div>

                </div>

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

                        <span>전체 앨범 보기</span>

                    )}

                </div>


                {/* 앨범 조회 상태 및 목록 */}
                {albumLoading ? (

                    <Loading
                        message="앨범 정보를 조회 중입니다."
                    />

                ) : albumError ? (

                    <ErrorMessage
                        message="앨범 정보를 불러올 수 없습니다."
                        onRetry={retryAlbums}
                    />

                ) : recentAlbums.length === 0 ? (

                    <EmptyState
                        message="발매 앨범이 없습니다."
                    />

                ) : (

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