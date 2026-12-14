import "./Music.css";
import { useSongDetailController } from "../../controllers/music/useSongDetailController";

import SongCard from "../../components/music/SongCard";
import AlbumCard from "../../components/music/AlbumCard";
import ReviewSection from "../../components/music/ReviewSection";
import EmptyState from "../../components/EmptyState";

// SCR-005 곡 상세 화면
export default function SongDetailPage() {

    // Controller에서 데이터 받아오기
    const {
        song,
        albums,
        reviews,
        tab,
        setTab,
        isLoggedIn,
        authLoading,
        loading,
        error,
        retry
    } = useSongDetailController();

    // 로딩 상태
    if (loading) {
        return <EmptyState message="곡 정보를 조회 중입니다." />;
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

    // 곡 정보가 없는 경우
    if (!song) {
        return <EmptyState message="곡 정보가 없습니다." />;
    }

    return (
        <div className="song-detail-page">

            {/* 곡 기본 정보 */}
            <SongCard
                song={song}
                detail={true}
            />

            {/* 수록 앨범 영역 */}
            <section className="song-detail-section">

                <h3>수록 앨범</h3>

                {/* 수록 앨범이 없는 경우 */}
                {albums.length === 0 && (
                    <EmptyState message="수록 앨범 정보가 없습니다." />
                )}

                {/* 수록 앨범 목록 */}
                <div className="song-album-grid">

                    {albums.map(album => (
                        <AlbumCard
                            key={album.albumId}
                            album={album}
                            grid={true}
                        />
                    ))}

                </div>

            </section>

            {/* 감상 기록 영역 */}
            <ReviewSection
                reviews={reviews}
                tab={tab}
                setTab={setTab}
                isLoggedIn={isLoggedIn}
                loading={authLoading}
                targetType="song"
                targetId={song.songId}
            />

        </div>
    );
}