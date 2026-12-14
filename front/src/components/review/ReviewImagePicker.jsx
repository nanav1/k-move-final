import { useRef, useEffect, useState } from "react";
import { createPortal } from "react-dom";
import { useEditorState } from "@tiptap/react";

import {
    ImagePlus,
    Images,
    Plus,
    X,
} from "lucide-react";

import {
    MAX_IMAGE_COUNT,
    ALLOWED_IMAGE_TYPES,
    validateImage,
    countImages,
    createImageDraft,
    reorderImageDraft,
    applyImageChanges,
} from "../../models/review/reviewImageModel";

export default function ReviewImagePicker({ editor }) {
    const inputRef = useRef(null);
    const dialogRef = useRef(null);
    const dragIdRef = useRef(null);
    const editorSnapshotRef = useRef(null);

    // 적용된 이미지 파일
    const imageFilesRef = useRef(new Map());

    // 아직 적용하지 않은 이미지 파일
    const pendingFilesRef = useRef(new Map());

    const [draft, setDraft] = useState([]);
    const [error, setError] = useState("");
    const [isDragging, setIsDragging] = useState(false);
    const [dragOverId, setDragOverId] = useState(null);

    // 현재 본문의 이미지 개수
    const imageCount = useEditorState({
        editor,
        selector: ({ editor }) =>
            editor ? countImages(editor.state.doc) : 0,
    }) ?? 0;

    // 컴포넌트 종료 시 미리보기 URL 해제
    useEffect(() => {
        const imageFiles = imageFilesRef.current;
        const pendingFiles = pendingFilesRef.current;

        return () => {
            imageFiles.forEach((file, url) => {
                URL.revokeObjectURL(url);
            });

            pendingFiles.forEach((file, url) => {
                URL.revokeObjectURL(url);
            });

            imageFiles.clear();
            pendingFiles.clear();
        };
    }, []);

    // 이미지 첨부 창 열기
    const openDialog = () => {
        editorSnapshotRef.current = {
            doc: editor.state.doc,
            position: editor.state.selection.to,
        };

        setDraft(createImageDraft(editor.state.doc));
        setError("");

        dialogRef.current?.showModal();
    };

    // 이미지 첨부 창 닫기
    const closeDialog = () => {
        dialogRef.current?.close();
    };

    // 적용하지 않은 이미지 정리
    const handleDialogClose = () => {
        pendingFilesRef.current.forEach((file, url) => {
            URL.revokeObjectURL(url);
        });

        pendingFilesRef.current.clear();

        dragIdRef.current = null;

        setDraft([]);
        setError("");
        setIsDragging(false);
        setDragOverId(null);

        if (!editor.isDestroyed) {
            editor.commands.focus();
        }
    };

    // 이미지 추가
    const addImages = (selectedFiles) => {
        const files = Array.from(selectedFiles || []);

        setError("");

        if (files.length === 0) return;

        if (draft.length + files.length > MAX_IMAGE_COUNT) {
            setError("사진은 최대 10장까지 첨부할 수 있습니다.");
            return;
        }

        // 파일 검증
        for (const file of files) {
            const validationError = validateImage(file);

            if (validationError) {
                setError(`${file.name}: ${validationError}`);
                return;
            }
        }

        // 임시 이미지 생성
        const newImages = files.map((file) => {
            const url = URL.createObjectURL(file);

            pendingFilesRef.current.set(url, file);

            return {
                id: crypto.randomUUID(),
                originalPos: null,
                attrs: {
                    src: url,
                    alt: file.name,
                },
            };
        });

        // 기존 커서 위치를 기준으로 목록에 삽입
        const position =
            editorSnapshotRef.current.position;

        setDraft((previous) => {
            const next = [...previous];

            const index = next.findIndex(
                (image) =>
                    image.originalPos !== null &&
                    image.originalPos >= position
            );

            next.splice(
                index === -1 ? next.length : index,
                0,
                ...newImages
            );

            return next;
        });
    };

    // 파일 선택
    const handleFileChange = (event) => {
        addImages(event.target.files);

        event.target.value = "";
    };

    // 이미지 삭제
    const handleRemove = (id) => {
        const image = draft.find(
            (item) => item.id === id
        );

        if (!image) return;

        const url = image.attrs.src;

        // 새로 추가한 이미지인 경우 임시 URL 해제
        if (pendingFilesRef.current.has(url)) {
            URL.revokeObjectURL(url);
            pendingFilesRef.current.delete(url);
        }

        setDraft((previous) =>
            previous.filter((item) => item.id !== id)
        );

        setError("");
    };

    // 외부 파일 드래그
    const handleFileDragOver = (event) => {
        event.preventDefault();

        if (event.dataTransfer.types.includes("Files")) {
            setIsDragging(true);
        }
    };

    // 외부 파일 드롭
    const handleFileDrop = (event) => {
        event.preventDefault();

        setIsDragging(false);

        if (dragIdRef.current) return;

        addImages(event.dataTransfer.files);
    };

    // 썸네일 드래그 시작
    const handleDragStart = (event, id) => {
        dragIdRef.current = id;

        event.dataTransfer.effectAllowed = "move";
        event.dataTransfer.setData("text/plain", id);
    };

    // 썸네일 순서 변경
    const handleReorderDrop = (event, targetId) => {
        const fromId = dragIdRef.current;

        if (!fromId) return;

        event.preventDefault();
        event.stopPropagation();

        setDraft((previous) =>
            reorderImageDraft(
                previous,
                fromId,
                targetId
            )
        );

        dragIdRef.current = null;
        setDragOverId(null);
    };

    // 드래그 종료
    const handleDragEnd = () => {
        dragIdRef.current = null;
        setDragOverId(null);
        setIsDragging(false);
    };

    // 변경 사항 적용
    const handleApply = () => {
        try {
            const snapshot = editorSnapshotRef.current;

            applyImageChanges(
                editor,
                draft,
                snapshot.position,
                snapshot.doc
            );

            // 적용된 파일을 실제 첨부 목록으로 이동
            pendingFilesRef.current.forEach((file, url) => {
                imageFilesRef.current.set(url, file);
            });

            pendingFilesRef.current.clear();

            closeDialog();
        } catch (error) {
            setError(
                error.message ||
                "이미지를 적용하지 못했습니다."
            );
        }
    };

    return (
        <div className="review-image-picker">

            {/* 사진 첨부 버튼 */}
            <button
                type="button"
                className="review-image-trigger"
                title="사진 첨부 및 관리"
                aria-label="사진 첨부 및 관리"
                onMouseDown={(e) => e.preventDefault()}
                onClick={openDialog}
            >
                <ImagePlus size={19} />

                <span>사진 첨부</span>

                <span className="review-image-count">
                    {imageCount}/{MAX_IMAGE_COUNT}
                </span>
            </button>

            {/* 이미지 첨부 모달 */}
            {createPortal(
                <dialog
                    ref={dialogRef}
                    className="review-image-dialog"
                    aria-labelledby="image-dialog-title"
                    onClose={handleDialogClose}
                >

                    {/* 헤더 */}
                    <div className="image-dialog-header">
                        <h3 id="image-dialog-title">
                            이미지 첨부
                        </h3>

                        <button
                            type="button"
                            aria-label="닫기"
                            onClick={closeDialog}
                        >
                            <X size={20} />
                        </button>
                    </div>

                    {/* 파일 선택 영역 */}
                    <div className="image-dialog-toolbar">
                        <input
                            ref={inputRef}
                            type="file"
                            accept={ALLOWED_IMAGE_TYPES.join(",")}
                            multiple
                            hidden
                            onChange={handleFileChange}
                        />

                        <button
                            type="button"
                            className="image-add-button"
                            disabled={
                                draft.length >= MAX_IMAGE_COUNT
                            }
                            onClick={() =>
                                inputRef.current?.click()
                            }
                        >
                            <Plus size={16} />
                            이미지 추가
                        </button>

                        <span className="image-dialog-count">
                            {draft.length}/{MAX_IMAGE_COUNT}장
                        </span>
                    </div>

                    {/* 이미지 드롭 및 미리보기 영역 */}
                    <div
                        className={
                            `image-upload-area ${
                                isDragging ? "dragging" : ""
                            }`
                        }
                        onDragOver={handleFileDragOver}
                        onDragLeave={() =>
                            setIsDragging(false)
                        }
                        onDrop={handleFileDrop}
                    >

                        {/* 사진이 없는 상태 */}
                        {draft.length === 0 ? (
                            <div className="image-empty-state">
                                <Images size={64} strokeWidth={1} />

                                <strong>
                                    이미지 쉽게 올리기
                                </strong>

                                <span>
                                    이미지를 드래그 앤 드롭으로
                                    올려주세요.
                                </span>
                            </div>
                        ) : (

                            /* 이미지 썸네일 그리드 */
                            <div className="image-thumbnail-grid">
                                {draft.map((image, index) => (
                                    <div
                                        key={image.id}
                                        className={
                                            `image-thumbnail-item ${
                                                dragOverId === image.id
                                                    ? "drag-over"
                                                    : ""
                                            }`
                                        }
                                        draggable
                                        onDragStart={(event) =>
                                            handleDragStart(
                                                event,
                                                image.id
                                            )
                                        }
                                        onDragOver={(event) => {
                                            event.preventDefault();

                                            if (dragIdRef.current) {
                                                setDragOverId(image.id);
                                            }
                                        }}
                                        onDrop={(event) =>
                                            handleReorderDrop(
                                                event,
                                                image.id
                                            )
                                        }
                                        onDragEnd={handleDragEnd}
                                    >
                                        <img
                                            src={image.attrs.src}
                                            alt={image.attrs.alt || ""}
                                            title={image.attrs.alt || ""}
                                            draggable={false}
                                        />

                                        {/* 이미지 번호 */}
                                        <span className="image-thumbnail-number">
                                            {index + 1}
                                        </span>

                                        {/* 이미지 삭제 */}
                                        <button
                                            type="button"
                                            className="image-thumbnail-remove"
                                            aria-label={`${index + 1}번 이미지 삭제`}
                                            title="이미지 삭제"
                                            onClick={() =>
                                                handleRemove(image.id)
                                            }
                                        >
                                            <X size={15} />
                                        </button>
                                    </div>
                                ))}

                                {/* 빈 이미지 슬롯 */}
                                {Array.from({
                                    length:
                                        MAX_IMAGE_COUNT - draft.length,
                                }).map((_, index) => (
                                    <div
                                        key={`empty-${index}`}
                                        className="image-thumbnail-empty"
                                    >
                                        {index === 0 && (
                                            <button
                                                type="button"
                                                title="이미지 추가"
                                                aria-label="이미지 추가"
                                                onClick={() =>
                                                    inputRef.current?.click()
                                                }
                                            >
                                                <Plus size={24} />
                                            </button>
                                        )}
                                    </div>
                                ))}
                            </div>
                        )}
                    </div>

                    {/* 안내 문구 */}
                    <div className="image-dialog-notice">
                        <p>
                            장당 최대 10MB, 총 10장까지
                            첨부할 수 있습니다.
                        </p>

                        <p>
                            JPG, JPEG, PNG, WebP 형식을 지원합니다.
                        </p>

                        <p>
                            이미지를 드래그하여 순서를
                            변경할 수 있습니다.
                        </p>

                        {error && (
                            <p
                                className="image-dialog-error"
                                role="alert"
                            >
                                {error}
                            </p>
                        )}
                    </div>

                    {/* 하단 버튼 */}
                    <div className="image-dialog-footer">
                        <button
                            type="button"
                            className="image-dialog-cancel"
                            onClick={closeDialog}
                        >
                            취소
                        </button>

                        <button
                            type="button"
                            className="image-dialog-confirm"
                            onClick={handleApply}
                        >
                            적용
                        </button>
                    </div>
                </dialog>,
                document.body
            )}
        </div>
    );
}