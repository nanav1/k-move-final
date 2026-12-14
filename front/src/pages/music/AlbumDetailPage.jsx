import "./Music.css";
import { useAlbumDetailController } from "../../controllers/music/useAlbumDetailController";

import ReviewSection from "../../components/music/ReviewSection";
import AlbumCard from "../../components/music/AlbumCard";
import SongCard from "../../components/music/SongCard";
import EmptyState from "../../components/EmptyState";
import Loading from "../../components/Loading";

// SCR-004 앨범 상세 화면
export default function AlbumDetailPage() {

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


    return (
        <div className="album-detail-page">

            {/* 앨범 기본 정보 */}
            <AlbumCard
                album={album}
                detail={true}
                trackCount={album ? tracks.length : null}
            />


            {/* 로딩 상태 */}
            {loading && (
                <Loading message="앨범 정보를 조회 중입니다." />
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


                    {/* 수록곡 정보 없음 */}
                    {tracks.length === 0 && (
                        <EmptyState
                            message={
                                loading
                                    ? "수록곡 정보를 조회 중입니다."
                                    : error || !album
                                        ? "수록곡 정보를 불러올 수 없습니다."
                                        : "수록곡 정보가 없습니다."
                            }
                        />
                    )}


                    {/* 수록곡 목록 */}
                    {tracks.map(track => (
                        <SongCard
                            key={
                                track.trackId ??
                                `${track.discNumber}-${track.trackPosition}`
                            }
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
                targetId={album?.albumId ?? null}
                disabled={!album?.albumId}
                pending={true}
            />

        </div>
    );
}