import { MAX_IMAGE_COUNT } from "./reviewImageModel";
import { getTrackReviewBlockId, getTrackReviewNodes, } from "./trackReviewModel";

// 본문 내부의 모든 노드 조회
function collectNodes(node, type) {

    if (!node) return [];

    const result = [];

    if (node.type === type) {
        result.push(node);
    }

    for (const child of node.content ?? []) {
        result.push(...collectNodes(child, type));
    }

    return result;
}


// 본문 작성 여부 확인
export function hasReviewContent(content) {

    const textNodes = collectNodes(content, "text");

    const hasText = textNodes.some(
        (node) => Boolean(node.text?.trim())
    );

    const hasImage =
        collectNodes(content, "image").length > 0;

    return hasText || hasImage;
}


// 첨부 이미지 개수 조회
export function getReviewImageCount(content) {

    return collectNodes(content, "image").length;
}




// 곡별 감상 데이터 검증
function validateTrackReviews(content, trackGroups) {

    const trackReviews = getTrackReviewNodes(content);

    const allowedTracks = new Set(
        (trackGroups ?? [])
            .flatMap((group) => group.tracks)
            .map(getTrackReviewBlockId)
            .filter(Boolean)
    );

    const usedTracks = new Set();

    for (const node of trackReviews) {

        const attrs = node.attrs ?? {};

        const blockId = getTrackReviewBlockId(attrs);

        if (!blockId || attrs.blockId !== blockId) {
            return "올바르지 않은 곡별 감상 정보가 있습니다.";
        }

        if (blockId.length > 100) {
            return "곡별 감상 식별자 길이가 올바르지 않습니다.";
        }

        if (!allowedTracks.has(blockId)) {
            return "감상 대상에 포함되지 않은 곡이 있습니다.";
        }

        if (usedTracks.has(blockId)) {
            return "중복된 곡별 감상이 있습니다.";
        }

        usedTracks.add(blockId);
    }

    return "";
}


// 공통 후기 입력값 검증
export function validateReview({
    title,
    content,
    trackGroups = null,
}) {

    if (!title?.trim()) {
        return "제목을 입력해주세요.";
    }

    if (Array.from(title.trim()).length > 255) {
        return "제목은 최대 255자까지 입력할 수 있습니다.";
    }

    if (!hasReviewContent(content)) {
        return "본문을 작성해주세요.";
    }

    if (getReviewImageCount(content) > MAX_IMAGE_COUNT) {
        return `사진은 최대 ${MAX_IMAGE_COUNT}장까지 첨부할 수 있습니다.`;
    }

    const trackError = validateTrackReviews(
        content,
        trackGroups
    );

    if (trackError) {
        return trackError;
    }

    return "";
}


// 공연 후기 입력값 검증
export function validateConcertReview({
    title,
    content,
    sessions,
    selectedSessionIds,
    trackGroups,
}) {

    if (selectedSessionIds.length === 0) {
        return "관람한 공연 회차를 선택해주세요.";
    }

    const validSessionIds = new Set(
        sessions.map(
            (session) => String(session.sessionId)
        )
    );

    const hasInvalidSession = selectedSessionIds.some(
        (id) => !validSessionIds.has(String(id))
    );

    if (hasInvalidSession) {
        return "선택할 수 없는 공연 회차가 포함되어 있습니다.";
    }

    return validateReview({
        title,
        content,
        trackGroups,
    });
}