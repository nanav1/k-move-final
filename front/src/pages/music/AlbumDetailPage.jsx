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
        loading
    } = useAlbumDetailController();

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
                    {tracks.length === 0 && (
                        <EmptyState message="수록곡 정보가 없습니다." />
                    )}

                    {tracks.map(track => (
                        <SongCard
                            key={track.trackNumber}
                            song={track}
                            track={true}
                        />
                    ))}

                </div>

            </section>
            <ReviewSection
                reviews={reviews}
                tab={tab}
                setTab={setTab}
                isLoggedIn={isLoggedIn}
                loading={loading}
                targetType="album"
                targetId={album.albumId}
            />
            
        </div>
    );
}