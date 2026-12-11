import { useEffect, useState } from "react";
import * as memberApi from "../../api/memberApi";

export function useFavoriteArtistsController() {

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


    // 목록 조회 재시도
    function handleRetry() {

        setRetry(prev => prev + 1);
    }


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


    // 즐겨찾기 해제 모달 상태 변경
    function handleRemoveDialogOpenChange(open) {

        if (!open && !processing) {
            setTargetArtist(null);
            setDialogError("");
        }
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


    // View에서 사용할 상태 및 함수
    return {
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
    };
}