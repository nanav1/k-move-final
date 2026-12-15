import {
    NodeViewWrapper,
    NodeViewContent,
} from "@tiptap/react";

import { GripVertical, X } from "lucide-react";

export default function TrackReviewNodeView({
    node,
    editor,
    deleteNode,
}) {
    const {
        blockId,
        trackNumber,
        songTitle,
        concertDate,
    } = node.attrs;

    return (
        <NodeViewWrapper
            className="track-review"
            id={blockId}
        >
            <div
                className="track-review-header"
                contentEditable={false}
            >
                {editor.isEditable && (
                    <span
                        className="track-review-drag"
                        data-drag-handle
                    >
                        <GripVertical size={18} />
                    </span>
                )}

                {concertDate && (
                    <span className="track-review-date">
                        {concertDate}
                    </span>
                )}

                <span className="track-review-number">
                    {String(trackNumber ?? "").padStart(2, "0")}.
                </span>

                <strong>{songTitle}</strong>

                {editor.isEditable && (
                    <button
                        type="button"
                        className="track-review-delete"
                        onClick={deleteNode}
                        title="곡별 감상 삭제"
                        aria-label="곡별 감상 삭제"
                    >
                        <X size={16} />
                    </button>
                )}
            </div>

            <NodeViewContent className="track-review-content" />

        </NodeViewWrapper>
    );
}