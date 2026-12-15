
import "./Music.css";
import { useSongDetailController } from "../../controllers/music/useSongDetailController";

import SongCard from "../../components/music/SongCard";
import AlbumCard from "../../components/music/AlbumCard";
import ReviewSection from "../../components/music/ReviewSection";

import EmptyState from "../../components/EmptyState";
import Loading from "../../components/Loading";
import ErrorMessage from "../../components/ErrorMessage";


// SCR-005 곡 상세 화면
export default function SongDetailPage() {

    const {

        // 곡 및 수록 앨범 정보
        song,
        albums,

        // 감상 기록
        reviews,
        tab,
        setTab,

        // 회원 인증 상태
        isLoggedIn,
        authLoading,

        // 감상 조회 상태
        reviewLoading,
        reviewError,

        // 곡 조회 상태
        loading,
        error,
        retry

    } = useSongDetailController();


    return (

        <div className="song-detail-page">

            {/* ========================================
                1. 곡 기본 정보
                항상 표시
                ======================================== */}

            <SongCard

                song={song}

                detail={true}

            />


            {/* 곡 조회 상태 */}
            {loading ? (

                <Loading
                    message="곡 정보를 조회 중입니다."
                />

            ) : error ? (

                <ErrorMessage

                    message={error}

                    onRetry={retry}

                />

            ) : null}


            {/* ========================================
                2. 수록 앨범 영역
                항상 표시
                ======================================== */}

            <section className="song-detail-section">

                <h3>수록 앨범</h3>


                {/* 수록 앨범 조회 상태 및 목록 */}
                {loading ? (

                    <Loading
                        message="수록 앨범 정보를 조회 중입니다."
                    />

                ) : error || !song ? (

                    // API 조회 실패
                    <ErrorMessage

                        message="수록 앨범 정보를 불러올 수 없습니다."

                        onRetry={retry}

                    />

                ) : albums.length === 0 ? (

                    // 정상 조회 후 수록 앨범 없음
                    <EmptyState
                        message="수록 앨범 정보가 없습니다."
                    />

                ) : (

                    // 실제 수록 앨범 목록
                    <div className="song-album-grid">

                        {albums.map(album => (

                            <AlbumCard

                                key={album.albumId}

                                album={album}

                                grid={true}

                            />

                        ))}

                    </div>

                )}

            </section>


            {/* ========================================
                3. 감상 기록 영역
                항상 표시
                ======================================== */}

            <ReviewSection

                // 감상 기록
                reviews={reviews}

                // 감상 탭
                tab={tab}
                setTab={setTab}

                // 회원 인증 상태
                isLoggedIn={isLoggedIn}
                loading={authLoading}

                // 감상 조회 상태
                reviewLoading={reviewLoading}
                reviewError={reviewError}

                // 조회 재시도
                onRetry={retry}

                // 감상 작성 대상
                targetType="song"
                targetId={song?.songId ?? null}

                // 곡 정보 미확보 시 작성 제한
                disabled={!song?.songId}

            />

        </div>

    );
}
