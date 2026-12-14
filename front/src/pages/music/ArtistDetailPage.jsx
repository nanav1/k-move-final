import "./Music.css";
import { Link } from "react-router-dom";
import { useArtistDetailController } from "../../controllers/music/useArtistDetailController";

import ArtistCard from "../../components/music/ArtistCard";
import ConcertCard from "../../components/music/ConcertCard";
import AlbumCard from "../../components/music/AlbumCard";
import EmptyState from "../../components/EmptyState";

// SCR-003 아티스트 상세 화면
export default function ArtistDetailPage() {

    // Controller에서 데이터 받아오기
    const {
        artist,
        upcomingConcerts,
        pastConcerts,
        recentAlbums,
        loading,
        error,
        retry
    } = useArtistDetailController();

    // 로딩 상태
    if (loading) {
        return <EmptyState message="아티스트 정보를 조회 중입니다." />;
    }

    // 조회 오류
    if (error) {
        return (
            <div className="music-search-error">

                <p>{error}</p>

                <button type="button" onClick={retry}>
                    다시 시도
                </button>

            </div>
        );
    }

    // 아티스트 정보가 없는 경우
    if (!artist) {
        return <EmptyState message="아티스트 정보가 없습니다." />;
    }

    return (
        <div className="artist-detail-page">

            {/* 아티스트 기본 정보 */}
            <ArtistCard artist={artist} detail={true} />

            {/* 공연 영역 */}
            <section className="artist-detail-section">

                <div className="artist-section-header">

                    <h3>공연</h3>

                    <Link to={`/artists/${artist.artistId}/concerts`}>
                        전체 공연 보기
                    </Link>

                </div>

                <div className="artist-concert-grid">

                    {/* 다가오는 공연 */}
                    <div className="artist-concert-section">

                        <h4>다가오는 공연</h4>

                        {upcomingConcerts.length === 0 && (
                            <EmptyState message="공연 정보를 준비 중입니다." />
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
                            <EmptyState message="공연 정보를 준비 중입니다." />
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

                    <Link to={`/artists/${artist.artistId}/albums`}>
                        전체 앨범 보기
                    </Link>

                </div>

                {recentAlbums.length === 0 && (
                    <EmptyState message="발매 앨범이 없습니다." />
                )}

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