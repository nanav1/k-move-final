
import "./Music.css";
import { useAlbumDetailController } from "../../controllers/music/useAlbumDetailController";

import ReviewSection from "../../components/music/ReviewSection";
import AlbumCard from "../../components/music/AlbumCard";
import SongCard from "../../components/music/SongCard";

import EmptyState from "../../components/EmptyState";
import Loading from "../../components/Loading";
import ErrorMessage from "../../components/ErrorMessage";
import BackLink from "../../components/BackLink";




// SCR-004 앨범 상세 화면
export default function AlbumDetailPage() {

    const {

        // 앨범 및 수록곡 정보
        album,
        tracks,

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

        // 앨범 조회 상태
        loading,
        error,
        retry

    } = useAlbumDetailController();


    return (

        <div className="album-detail-page">

            {album?.artistId && (
                <BackLink to={`/artists/${album.artistId}`}>
                    아티스트 상세
                </BackLink>
            )}


            {/* ========================================
                1. 앨범 기본 정보
                항상 표시
                ======================================== */}

            <AlbumCard

                album={album}

                detail={true}

                trackCount={album?.trackCount ?? null}

            />


            {/* 앨범 조회 상태 */}
            {loading ? (

                <Loading
                    message="앨범 정보를 조회 중입니다."
                />

            ) : error ? (

                <ErrorMessage
                    message={error}
                    onRetry={retry}
                />

            ) : null}


            {/* ========================================
                2. 수록곡 영역
                항상 표시
                ======================================== */}

            <section className="album-detail-section">

                <h3>수록곡</h3>

                <div className="album-track-list">

                    {/* 수록곡 목록 헤더 */}
                    <div className="album-track-header">

                        <span>#</span>

                        <span>곡명</span>

                        <span>재생 시간</span>

                    </div>


                    {/* 수록곡 조회 상태 및 목록 */}
                    {loading ? (

                        <Loading
                            message="수록곡 정보를 조회 중입니다."
                        />

                    ) : error || !album ? (

                        // API 조회 실패
                        <ErrorMessage

                            message="수록곡 정보를 불러올 수 없습니다."

                            onRetry={retry}

                        />

                    ) : tracks.length === 0 ? (

                        // 정상 조회 후 수록곡 정보 없음
                        <EmptyState
                            message="수록곡 정보가 없습니다."
                        />

                    ) : (

                        // 실제 수록곡 목록
                        tracks.map(track => (

                            <SongCard

                                key={
                                    track.trackId ??
                                    `${track.discNo}-${track.trackPosition}`
                                }

                                song={track}

                                track={true}

                            />

                        ))

                    )}

                </div>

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
                targetType="album"
                targetId={album?.albumId ?? null}

                // 앨범 정보 미확보 시 작성 제한
                disabled={!album?.albumId}

            />

        </div>

    );
}
