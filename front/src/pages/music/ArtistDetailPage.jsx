import "./Music.css";
import { Link } from "react-router-dom";
import { useArtistDetailController } from "../../controllers/music/useArtistDetailController";

import ArtistCard from "../../components/music/ArtistCard";
import ConcertCard from "../../components/music/ConcertCard";
import AlbumCard from "../../components/music/AlbumCard";
import EmptyState from "../../components/EmptyState";
import Loading from "../../components/Loading";

// SCR-003 아티스트 상세 화면
export default function ArtistDetailPage() {

    const {
        artist,
        upcomingConcerts,
        pastConcerts,
        recentAlbums,
        loading,
        error,
        retry
    } = useArtistDetailController();


    return (
        <div className="artist-detail-page">

            {/* 아티스트 기본 정보 */}
            <ArtistCard
                artist={artist}
                detail={true}
            />


            {/* 로딩 상태 */}
            {loading && (
                <Loading message="아티스트 정보를 조회 중입니다." />
            )}


            {/* 조회 오류 */}
            {!loading && error && (
                <div className="music-search-error">

                    <p>{error}</p>

                    <button type="button" onClick={retry}>
                        다시 시도
                    </button>

                </div>
            )}


            {/* 공연 영역 */}
            <section className="artist-detail-section">

                <div className="artist-section-header">

                    <h3>공연</h3>

                    {artist?.artistId ? (
                        <Link to={`/artists/${artist.artistId}/concerts`}>
                            전체 공연 보기
                        </Link>
                    ) : (
                        <span>전체 공연 보기</span>
                    )}

                </div>


                <div className="artist-concert-grid">

                    {/* 다가오는 공연 */}
                    <div className="artist-concert-section">

                        <h4>다가오는 공연</h4>

                        {upcomingConcerts.length === 0 && (
                            <EmptyState message="공연 정보를 불러올 수 없습니다." />
                        )}

                        {upcomingConcerts.map(concert => (
                            <ConcertCard
                                key={concert.concertId}
                                concert={concert}
                            />
                        ))}

                    </div>


                    {/* 지난 공연 */}
                    <div className="artist-concert-section">

                        <h4>지난 공연</h4>

                        {pastConcerts.length === 0 && (
                            <EmptyState message="공연 정보를 불러올 수 없습니다." />
                        )}

                        {pastConcerts.map(concert => (
                            <ConcertCard
                                key={concert.concertId}
                                concert={concert}
                            />
                        ))}

                    </div>

                </div>

            </section>


            {/* 최근 발매 앨범 */}
            <section className="artist-detail-section">

                <div className="artist-section-header">

                    <h3>최근 발매 앨범</h3>

                    {artist?.artistId ? (
                        <Link to={`/artists/${artist.artistId}/albums`}>
                            전체 앨범 보기
                        </Link>
                    ) : (
                        <span>전체 앨범 보기</span>
                    )}

                </div>


                {/* 앨범 정보 없음 */}
                {recentAlbums.length === 0 && (
                    <EmptyState
                        message={
                            loading
                                ? "앨범 정보를 조회 중입니다."
                                : error
                                    ? "앨범 정보를 불러올 수 없습니다."
                                    : "발매 앨범이 없습니다."
                        }
                    />
                )}


                {/* 앨범 목록 */}
                <div className="artist-album-grid">

                    {recentAlbums.map(album => (
                        <AlbumCard
                            key={album.albumId}
                            album={album}
                            grid={true}
                        />
                    ))}

                </div>

            </section>

        </div>
    );
}