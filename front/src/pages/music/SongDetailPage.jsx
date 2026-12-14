import "./Music.css";
import { useSongDetailController } from "../../controllers/music/useSongDetailController";

import SongCard from "../../components/music/SongCard";
import AlbumCard from "../../components/music/AlbumCard";
import ReviewSection from "../../components/music/ReviewSection";
import EmptyState from "../../components/EmptyState";
import Loading from "../../components/Loading";

// SCR-005 곡 상세 화면
export default function SongDetailPage() {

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


    return (
        <div className="song-detail-page">

            {/* 곡 기본 정보 */}
            <SongCard
                song={song}
                detail={true}
            />


            {/* 로딩 상태 */}
            {loading && (
                <Loading message="곡 정보를 조회 중입니다." />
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


            {/* 수록 앨범 영역 */}
            <section className="song-detail-section">

                <h3>수록 앨범</h3>


                {/* 수록 앨범 정보 없음 */}
                {albums.length === 0 && (
                    <EmptyState
                        message={
                            loading
                                ? "수록 앨범 정보를 조회 중입니다."
                                : error || !song
                                    ? "수록 앨범 정보를 불러올 수 없습니다."
                                    : "수록 앨범 정보가 없습니다."
                        }
                    />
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
                targetId={song?.songId ?? null}
                disabled={!song?.songId}
                pending={true}
            />

        </div>
    );
}