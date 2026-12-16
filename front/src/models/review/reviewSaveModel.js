import { REVIEW_TYPES } from "./reviewDetailModel";
import { getReviewImageNodes } from "./reviewImageModel";
import { validateReview } from "./reviewValidationModel";
import { createReview, updateReview } from "../../api/reviewApi";
import { prepareReviewContent } from "./reviewImageModel";
import { uploadReviewImage } from "../../api/imageApi";

// 숫자 식별자 변환 및 검증
function toIntegerId(value) {

    const id = Number(value);

    if (
        !Number.isInteger(id) ||
        id <= 0 ||
        id > 2147483647
    ) {
        throw new Error(
            "올바르지 않은 식별자입니다."
        );
    }

    return id;
}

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
        ? toIntegerId(targetId)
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
        ? [...new Set(selectedSessionIds.map(toIntegerId))]
        : [],
    };
}


// 후기 등록 및 수정
export async function saveReview(
    reviewId,
    data,
    imageFiles = new Map(),
    uploadedUrls = new Map()
) {

    // 신규 이미지 업로드 및 본문 주소 변환
    const content = await prepareReviewContent(
        data.content,
        imageFiles,
        uploadReviewImage,
        uploadedUrls
    );

    // 저장용 데이터 생성
    const payload = createReviewSaveData({
        ...data,
        content,
    });

    const response = reviewId
        ? await updateReview(reviewId, payload)
        : await createReview(payload);

    if (
        !response.success ||
        !response.data?.review?.reviewId
    ) {
        throw new Error(
            response.message ||
            "기록을 저장하지 못했습니다."
        );
    }

    return response.data.review;
}