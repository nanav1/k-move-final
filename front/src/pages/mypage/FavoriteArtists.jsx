
import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { Music, Star, Bell, BellOff } from "lucide-react";
import { AlertDialog } from "radix-ui";
import * as memberApi from "../../api/memberApi";

import Loading from "../../components/Loading";
import EmptyState from "../../components/EmptyState";
import ErrorMessage from "../../components/ErrorMessage";

// 관심 아티스트 관리
export default function FavoriteArtists() {

    const [favorites, setFavorites] = useState([]);
    const [loading, setLoading] = useState(true);
    const [processing, setProcessing] = useState(false);
    const [error, setError] = useState("");
    const [message, setMessage] = useState("");
    const [retry, setRetry] = useState(0);

    // 즐겨찾기 해제 확인 모달
    const [targetArtist, setTargetArtist] = useState(null);
    const [dialogError, setDialogError] = useState("");


    // 즐겨찾기 목록 조회
    useEffect(() => {

        let active = true;

        async function loadFavorites() {

            setLoading(true);
            setError("");

            try {
                const response = await memberApi.getFavorites();

                if (!active) return;

                if (response.success && Array.isArray(response.data)) {
                    setFavorites(response.data);

                } else {
                    setError(
                        response.message ||
                        "관심 아티스트를 불러오지 못했습니다."
                    );
                }

            } catch (err) {

                if (!active) return;

                setError(
                    err.response?.data?.message ||
                    "관심 아티스트를 불러오지 못했습니다."
                );

            } finally {
                if (active) setLoading(false);
            }
        }

        loadFavorites();

        return () => {
            active = false;
        };

    }, [retry]);


    // 알림 설정 변경
    async function handleNotification(artistId, enabled) {

        if (processing) return;

        setProcessing(true);
        setMessage("");

        try {
            const response =
                await memberApi.updateFavoriteNotification(
                    artistId,
                    { notificationEnabled: enabled }
                );

            if (!response.success) {
                throw new Error(
                    response.message ||
                    "알림 설정 변경에 실패했습니다."
                );
            }

            setFavorites(prev =>
                prev.map(artist =>
                    artist.artistId === artistId
                        ? {
                            ...artist,
                            notificationEnabled: enabled
                        }
                        : artist
                )
            );

        } catch (err) {
            setMessage(
                err.response?.data?.message ||
                err.message ||
                "알림 설정 변경에 실패했습니다."
            );

        } finally {
            setProcessing(false);
        }
    }


    // 즐겨찾기 해제 모달 열기
    function openRemoveDialog(artist) {

        setMessage("");
        setDialogError("");
        setTargetArtist(artist);
    }


    // 즐겨찾기 해제
    async function handleRemove() {

        if (!targetArtist || processing) return;

        setProcessing(true);
        setDialogError("");

        const artistId = targetArtist.artistId;

        try {
            const response = await memberApi.removeFavorite(artistId);

            if (!response.success) {
                throw new Error(
                    response.message ||
                    "즐겨찾기 해제에 실패했습니다."
                );
            }

            setFavorites(prev =>
                prev.filter(
                    artist => artist.artistId !== artistId
                )
            );

            setTargetArtist(null);

        } catch (err) {
            setDialogError(
                err.response?.data?.message ||
                err.message ||
                "즐겨찾기 해제에 실패했습니다."
            );

        } finally {
            setProcessing(false);
        }
    }


    // 로딩
    if (loading) {
        return <Loading />;
    }

    // 조회 오류
    if (error) {
        return (
            <ErrorMessage
                message={error}
                onRetry={() => setRetry(prev => prev + 1)}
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
                onOpenChange={open => {
                    if (!open && !processing) {
                        setTargetArtist(null);
                        setDialogError("");
                    }
                }}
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
