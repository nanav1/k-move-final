import "./Music.css";
import { useAlbumDetailController } from "../../controllers/music/useAlbumDetailController";

import ReviewSection from "../../components/music/ReviewSection";
import AlbumCard from "../../components/music/AlbumCard";
import SongCard from "../../components/music/SongCard";
import EmptyState from "../../components/EmptyState";

// SCR-004 앨범 상세 화면
export default function AlbumDetailPage() {

    // Controller에서 데이터 받아오기
    const {
        album,
        tracks,
        reviews,
        tab,
        setTab,
        isLoggedIn,
        authLoading,
        loading,
        error,
        retry
    } = useAlbumDetailController();

    // 로딩 상태
    if (loading) {
        return <EmptyState message="앨범 정보를 조회 중입니다." />;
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

    // 앨범 정보가 없는 경우
    if (!album) {
        return <EmptyState message="앨범 정보가 없습니다." />;
    }

    return (
        <div className="album-detail-page">

            {/* 앨범 기본 정보 */}
            <AlbumCard
                album={album}
                detail={true}
                trackCount={tracks.length}
            />

            {/* 수록곡 영역 */}
            <section className="album-detail-section">

                <h3>수록곡</h3>

                <div className="album-track-list">

                    {/* 수록곡 목록 헤더 */}
                    <div className="album-track-header">
                        <span>#</span>
                        <span>곡명</span>
                        <span>재생 시간</span>
                    </div>

                    {/* 수록곡이 없는 경우 */}
                    {tracks.length === 0 && (
                        <EmptyState message="수록곡 정보가 없습니다." />
                    )}

                    {/* 수록곡 목록 */}
                    {tracks.map(track => (
                        <SongCard
                            key={track.trackId ??
                                `${track.discNumber}-${track.trackPosition}`}
                            song={track}
                            track={true}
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
                targetType="album"
                targetId={album.albumId}
            />

        </div>
    );
}