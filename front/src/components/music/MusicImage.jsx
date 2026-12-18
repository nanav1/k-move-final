import { UserRound, Disc3, Music } from "lucide-react";

import { useMusicImage } from "../../hooks/useMusicImage";


// 음악 공통 이미지 컴포넌트
export default function MusicImage({
    type,
    mbid,
    imageUrl: initialImageUrl,
    alt = "",
    enabled = true,
}) {

    const {
        imageRef,
        imageUrl,
        handleImageError,
    } = useMusicImage({
        type,
        mbid,
        initialImageUrl,
        enabled,
    });


    // 이미지가 없을 경우 기본 아이콘
    const icons = {
        artist: UserRound,
        "release-group": Disc3,
        recording: Music,
    };

    const FallbackIcon = icons[type] ?? Music;


    return (
        <div
            ref={imageRef}
            className="music-search-image"
        >

            {imageUrl ? (

                <img
                    src={imageUrl}
                    alt={alt}
                    loading="lazy"
                    decoding="async"
                    onError={handleImageError}
                />

            ) : (

                <FallbackIcon />

            )}

        </div>
    );
}