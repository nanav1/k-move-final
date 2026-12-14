import { REVIEW_TYPES } from "./reviewDetailModel";
import { getReviewImageNodes } from "./reviewImageModel";
import { validateReview } from "./reviewValidationModel";


// 후기 저장용 데이터 생성
export function createReviewSaveData({
    type,
    targetId,
    title,
    content,
    isPublic,
    selectedSessionIds = [],
    releaseId = null,
    trackGroups = null,
}) {

    if (!Object.values(REVIEW_TYPES).includes(type)) {
        throw new Error("올바르지 않은 기록 유형입니다.");
    }

    if (!targetId) {
        throw new Error("기록 대상이 지정되지 않았습니다.");
    }

    if (content?.type !== "doc") {
        throw new Error("본문 형식이 올바르지 않습니다.");
    }

    // 업로드되지 않은 이미지 확인
    const hasPendingImage = getReviewImageNodes(content).some(
        (image) => image.attrs?.src?.startsWith("blob:")
    );

    if (hasPendingImage) {
        throw new Error("업로드되지 않은 이미지가 있습니다.");
    }
    
    // 저장 데이터 최종 검증
    const validationError = validateReview({
        title,
        content,
        trackGroups,
    });

    if (validationError) {
        throw new Error(validationError);
    }

    return {
        reviewType: type,

        concertId: type === REVIEW_TYPES.CONCERT
            ? targetId
            : null,

        albumId: type === REVIEW_TYPES.ALBUM
            ? targetId
            : null,

        songId: type === REVIEW_TYPES.SONG
            ? targetId
            : null,

        releaseId: type === REVIEW_TYPES.ALBUM
            ? releaseId
            : null,

        title: title.trim(),
        bodyJson: content,
        isPublic: isPublic === true,

        sessionIds: type === REVIEW_TYPES.CONCERT
            ? [...new Set(selectedSessionIds.map(String))]
            : [],
    };
}