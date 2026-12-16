import { useState } from "react";
import { Link, useLocation } from "react-router-dom";
import { Heart } from "lucide-react";
import { AlertDialog } from "radix-ui";

import { useAuth } from "../../contexts/AuthContext";

import {
    toggleArtistFavorite
} from "../../models/music/musicModel";

import "./MusicCard.css";
import "../../pages/mypage/MyPage.css";


// 회원 즐겨찾기 버튼
function MemberFavoriteButton({
    artistId,
    isFavorite
}) {

    const [favorite, setFavorite] = useState(isFavorite);
    const [processing, setProcessing] = useState(false);
    const [error, setError] = useState("");

    // 즐겨찾기 해제 확인 모달
    const [confirmOpen, setConfirmOpen] = useState(false);


    // 즐겨찾기 버튼 클릭
    function handleFavorite() {

        if (processing || !artistId) return;

        setError("");

        // 이미 등록된 아티스트는 해제 확인 모달 표시
        if (favorite) {

            setConfirmOpen(true);
            return;
        }

        // 미등록 아티스트는 즉시 즐겨찾기 등록
        executeFavorite();
    }


    // 즐겨찾기 등록 및 해제 API 호출
    async function executeFavorite() {

        if (processing || !artistId) return;

        setProcessing(true);
        setError("");

        try {

            const nextFavorite = await toggleArtistFavorite(
                artistId,
                favorite
            );

            setFavorite(nextFavorite);
            setConfirmOpen(false);

        } catch (err) {

            setError(
                err.response?.data?.message ||
                err.message ||
                "즐겨찾기 변경에 실패했습니다."
            );

        } finally {

            setProcessing(false);
        }
    }


    // 해제 확인 모달 상태 변경
    function handleDialogOpenChange(open) {

        if (processing) return;

        setConfirmOpen(open);
        setError("");
    }


    return (
        <>
            {/* 즐겨찾기 버튼 */}
            <button
                type="button"
                className="music-favorite-button"
                aria-label={
                    favorite ? "즐겨찾기 해제" : "즐겨찾기 등록"
                }
                aria-pressed={favorite}
                onClick={handleFavorite}
                disabled={
                    processing ||
                    !artistId ||
                    typeof isFavorite !== "boolean"
                }
            >
                <Heart
                    className={favorite ? "favorite-active" : ""}
                    fill={favorite ? "currentColor" : "none"}
                />
            </button>


            {/* 일반 요청 오류 */}
            {error && !confirmOpen && (
                <span role="alert">{error}</span>
            )}


            {/* 즐겨찾기 해제 확인 모달 */}
            <AlertDialog.Root
                open={confirmOpen}
                onOpenChange={handleDialogOpenChange}
            >

                <AlertDialog.Portal>

                    <AlertDialog.Overlay
                        className="favorite-dialog-overlay"
                    />

                    <AlertDialog.Content
                        className="favorite-dialog"
                    >

                        <AlertDialog.Title
                            className="favorite-dialog-title"
                        >
                            즐겨찾기 해제
                        </AlertDialog.Title>

                        <AlertDialog.Description
                            className="favorite-dialog-description"
                        >
                            이 아티스트를 관심 아티스트에서
                            해제할까요?
                        </AlertDialog.Description>


                        {/* 해제 요청 오류 */}
                        {error && (
                            <p
                                className="favorite-message"
                                role="alert"
                            >
                                {error}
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
                                onClick={executeFavorite}
                                disabled={processing}
                            >
                                {processing ? "처리 중..." : "해제"}
                            </button>

                        </div>

                    </AlertDialog.Content>

                </AlertDialog.Portal>

            </AlertDialog.Root>
        </>
    );
}


// 즐겨찾기 공통 컴포넌트
export default function FavoriteButton({
    artistId,
    isFavorite
}) {

    const {
        user,
        isLoggedIn,
        loading
    } = useAuth();

    const location = useLocation();


    // 인증 확인 중
    if (loading) {
        return (
            <button
                type="button"
                className="music-favorite-button"
                aria-label="즐겨찾기"
                disabled
            >
                <Heart />
            </button>
        );
    }


    // 비회원은 로그인 화면으로 이동
    if (!isLoggedIn) {
        return (
            <Link
                to="/login"
                state={{ from: location }}
                className="music-favorite-button"
                aria-label="로그인 후 즐겨찾기"
            >
                <Heart />
            </Link>
        );
    }


    // 회원 즐겨찾기 버튼
    return (
        <MemberFavoriteButton
            key={`${user?.id}:${artistId}:${isFavorite}`}
            artistId={artistId}
            isFavorite={isFavorite}
        />
    );
}