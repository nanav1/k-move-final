import { Fragment, Slice } from "@tiptap/pm/model";

export const MAX_IMAGE_COUNT = 10;
export const MAX_IMAGE_SIZE = 10 * 1024 * 1024;

export const ALLOWED_IMAGE_TYPES = [
    "image/jpeg",
    "image/png",
    "image/webp",
];

// 이미지 파일 검증
export function validateImage(file) {
    if (!ALLOWED_IMAGE_TYPES.includes(file.type)) {
        return "JPG, PNG, WebP 형식만 첨부할 수 있습니다.";
    }

    if (file.size > MAX_IMAGE_SIZE) {
        return "사진은 장당 10MB 이하만 첨부할 수 있습니다.";
    }

    if (file.size === 0) {
        return "비어 있는 파일은 첨부할 수 없습니다.";
    }

    return null;
}

// 본문에 포함된 전체 이미지 조회
export function getImages(doc) {
    const images = [];

    doc.descendants((node, pos) => {
        if (node.type.name === "image") {
            images.push({
                pos,
                attrs: { ...node.attrs },
            });
        }
    });

    return images;
}

// 이미지 개수 확인
export function countImages(doc) {
    return getImages(doc).length;
}

// 모달에서 사용할 임시 이미지 목록 생성
export function createImageDraft(doc) {
    return getImages(doc).map((image) => ({
        id: crypto.randomUUID(),
        originalPos: image.pos,
        attrs: image.attrs,
    }));
}

// 이미지 순서 변경
export function reorderImageDraft(images, fromId, toId) {
    const fromIndex = images.findIndex(
        (image) => image.id === fromId
    );

    const toIndex = images.findIndex(
        (image) => image.id === toId
    );

    if (
        fromIndex < 0 ||
        toIndex < 0 ||
        fromIndex === toIndex
    ) {
        return images;
    }

    const reordered = [...images];

    const [moved] = reordered.splice(fromIndex, 1);

    reordered.splice(toIndex, 0, moved);

    return reordered;
}

// 모달의 변경 사항을 본문에 반영
export function applyImageChanges(
    editor,
    draft,
    insertionPos,
    originalDoc
) {
    const { state, view } = editor;

    if (!state.doc.eq(originalDoc)) {
        throw new Error(
            "본문이 변경되었습니다. 첨부 창을 다시 열어주세요."
        );
    }

    if (draft.length > MAX_IMAGE_COUNT) {
        throw new Error("사진은 최대 10장까지 첨부할 수 있습니다.");
    }

    const originalImages = getImages(state.doc);

    const remainingPositions = new Set(
        draft
            .filter((image) => image.originalPos !== null)
            .map((image) => image.originalPos)
    );

    const tr = state.tr;

    // 삭제된 이미지 제거
    [...originalImages].reverse().forEach((image) => {
        if (remainingPositions.has(image.pos)) return;

        const node = tr.doc.nodeAt(image.pos);

        if (!node) return;

        const resolved = tr.doc.resolve(image.pos);

        if (
            resolved.parent.canReplace(
                resolved.index(),
                resolved.index() + 1
            )
        ) {
            tr.delete(
                image.pos,
                image.pos + node.nodeSize
            );
        } else {
            tr.replaceWith(
                image.pos,
                image.pos + node.nodeSize,
                state.schema.nodes.paragraph.create()
            );
        }
    });

    // 새 이미지 삽입
    const newImages = draft
        .filter((image) => image.originalPos === null)
        .map((image) =>
            state.schema.nodes.image.create(image.attrs)
        );

    if (newImages.length > 0) {
        const position = tr.mapping.map(insertionPos);

        tr.replaceRange(
            position,
            position,
            new Slice(
                Fragment.fromArray(newImages),
                0,
                0
            )
        );
    }

    // 본문 이미지 위치 조회
    const imageSlots = getImages(tr.doc);

    if (imageSlots.length !== draft.length) {
        throw new Error("이미지 삽입에 실패했습니다.");
    }

    // 이미지 위치를 유지하면서 순서 반영
    for (let i = imageSlots.length - 1; i >= 0; i--) {
        const slot = imageSlots[i];

        const currentNode = tr.doc.nodeAt(slot.pos);

        const newNode = state.schema.nodes.image.create(
            draft[i].attrs
        );

        if (!currentNode.eq(newNode)) {
            tr.replaceWith(
                slot.pos,
                slot.pos + currentNode.nodeSize,
                newNode
            );
        }
    }

    tr.doc.check();

    if (tr.docChanged) {
        view.dispatch(tr);
    }
}