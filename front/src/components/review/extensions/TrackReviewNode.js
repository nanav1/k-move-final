import { Node, mergeAttributes } from "@tiptap/core";
import { ReactNodeViewRenderer } from "@tiptap/react";
import TrackReviewNodeView from "./TrackReviewNodeView";

const TrackReviewNode = Node.create({
    name: "trackReview",

    group: "block",

    content: "(paragraph | heading | bulletList | orderedList | blockquote | codeBlock | horizontalRule | image)+",

    draggable: true,
    defining: true,
    isolating: true,

    addAttributes() {
        return {
            blockId: { default: null },
            sourceType: { default: null },
            sourceId: { default: null },
            sourceItemId: { default: null },
            recordingMbid: { default: null },
            trackNumber: { default: null },
            songTitle: { default: "" },
            concertDate: { default: null },
        };
    },

    parseHTML() {
        return [
            {
                tag: 'div[data-type="track-review"]',
            },
        ];
    },

    renderHTML({ HTMLAttributes }) {
        return [
            "div",
            mergeAttributes(HTMLAttributes, {
                "data-type": "track-review",
            }),
            0,
        ];
    },

    addNodeView() {
        return ReactNodeViewRenderer(TrackReviewNodeView);
    },

    addCommands() {
        return {
            insertTrackReview:
                (attrs) =>
                ({ state, commands }) => {
                    if (
                        !attrs.sourceType ||
                        attrs.sourceId == null ||
                        attrs.sourceItemId == null
                    ) {
                        return false;
                    }

                    const blockId = [
                        attrs.sourceType,
                        attrs.sourceId,
                        attrs.sourceItemId,
                    ].map(encodeURIComponent).join(":");

                    let exists = false;

                    state.doc.descendants((node) => {
                        if (
                            node.type.name === this.name &&
                            node.attrs.blockId === blockId
                        ) {
                            exists = true;
                        }
                    });

                    if (exists) return false;

                    const { $from } = state.selection;

                    const position =
                        $from.depth > 0
                            ? $from.after(1)
                            : $from.pos;

                    return commands.insertContentAt(position, {
                        type: this.name,
                        attrs: {
                            ...attrs,
                            blockId,
                        },
                        content: [
                            {
                                type: "paragraph",
                            },
                        ],
                    });
                },
        };
    },
});

export default TrackReviewNode;