import { Link } from "react-router-dom";
import { Music, Star, Bell, BellOff } from "lucide-react";
import { AlertDialog } from "radix-ui";

import { useFavoriteArtistsController } from "../../controllers/member/useFavoriteArtistsController";

import Loading from "../../components/Loading";
import EmptyState from "../../components/EmptyState";
import ErrorMessage from "../../components/ErrorMessage";

// 관심 아티스트 관리
export default function FavoriteArtists() {

    const {
        favorites,
        loading,
        processing,
        error,
        message,
        targetArtist,
        dialogError,
        handleRetry,
        handleNotification,
        openRemoveDialog,
        handleRemoveDialogOpenChange,
        handleRemove
    } = useFavoriteArtistsController();

    // 로딩
    if (loading) {
        return <Loading />;
    }

    // 조회 오류
    if (error) {
        return (
            <ErrorMessage
                message={error}
                onRetry={handleRetry}
            />
        );
    }


    return (
        <section className="favorite-section">

            <div className="favorite-heading">
                <h2>관심 아티스트</h2>
                <span>{favorites.length}명</span>
            </div>

            {message && (
                <p className="favorite-message" role="alert">
                    {message}
                </p>
            )}

            {favorites.length === 0 ? (

                <EmptyState
                    message="등록된 관심 아티스트가 없습니다."
                />

            ) : (

                <div className="favorite-grid">

                    {favorites.map(artist => (

                        <article
                            key={artist.artistId}
                            className="favorite-card"
                        >

                            {/* 우상단 액션 버튼 */}
                            <div className="favorite-card-actions">

                                {/* 알림 설정 */}
                                <button
                                    type="button"
                                    className={
                                        artist.notificationEnabled
                                            ? "favorite-icon-button active"
                                            : "favorite-icon-button"
                                    }
                                    aria-label={`${artist.artistName} 알림 ${
                                        artist.notificationEnabled
                                            ? "끄기"
                                            : "켜기"
                                    }`}
                                    title={
                                        artist.notificationEnabled
                                            ? "알림 끄기"
                                            : "알림 켜기"
                                    }
                                    disabled={processing}
                                    onClick={() =>
                                        handleNotification(
                                            artist.artistId,
                                            !artist.notificationEnabled
                                        )
                                    }
                                >
                                    {artist.notificationEnabled ? (
                                        <Bell size={18} />
                                    ) : (
                                        <BellOff size={18} />
                                    )}
                                </button>

                                {/* 즐겨찾기 해제 */}
                                <button
                                    type="button"
                                    className="favorite-icon-button active star"
                                    aria-label={`${artist.artistName} 즐겨찾기 해제`}
                                    title="즐겨찾기 해제"
                                    disabled={processing}
                                    onClick={() => openRemoveDialog(artist)}
                                >
                                    <Star size={18} fill="currentColor" />
                                </button>

                            </div>

                            {/* 아티스트 상세 화면 링크 */}
                            <Link
                                to={`/artists/${artist.artistId}`}
                                className="favorite-card-link"
                            >

                                {artist.artistImageUrl ? (

                                    <img
                                        className="favorite-card-avatar"
                                        src={artist.artistImageUrl}
                                        alt={`${artist.artistName} 프로필`}
                                    />

                                ) : (

                                    <div className="favorite-card-avatar empty">
                                        <Music size={26} />
                                    </div>
                                )}

                                <span className="favorite-card-name">
                                    {artist.artistName}
                                </span>

                            </Link>

                        </article>

                    ))}

                </div>
            )}


            {/* 즐겨찾기 해제 확인 모달 */}
            <AlertDialog.Root
                open={!!targetArtist}
                onOpenChange={handleRemoveDialogOpenChange}
            >

                <AlertDialog.Portal>

                    <AlertDialog.Overlay
                        className="favorite-dialog-overlay"
                    />

                    <AlertDialog.Content className="favorite-dialog">

                        <AlertDialog.Title className="favorite-dialog-title">
                            즐겨찾기 해제
                        </AlertDialog.Title>

                        <AlertDialog.Description className="favorite-dialog-description">
                            {targetArtist?.artistName}을(를) 관심 아티스트에서
                            해제할까요?
                        </AlertDialog.Description>

                        {/* 해제 요청 오류 */}
                        {dialogError && (
                            <p className="favorite-message" role="alert">
                                {dialogError}
                            </p>
                        )}

                        <div className="favorite-dialog-actions">

                            <AlertDialog.Cancel asChild>
                                <button
                                    type="button"
                                    className="favorite-dialog-button"
                                    disabled={processing}
                                >
                                    취소
                                </button>
                            </AlertDialog.Cancel>

                            <button
                                type="button"
                                className="favorite-dialog-button danger"
                                onClick={handleRemove}
                                disabled={processing}
                            >
                                {processing ? "처리 중..." : "해제"}
                            </button>

                        </div>

                    </AlertDialog.Content>

                </AlertDialog.Portal>

            </AlertDialog.Root>

        </section>
    );
}
