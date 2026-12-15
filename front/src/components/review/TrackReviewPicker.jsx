import { useEditorState } from "@tiptap/react";
import { Check, Plus } from "lucide-react";
import { getTrackReviewBlockId } from "../../models/review/trackReviewModel";

export default function TrackReviewPicker({
    editor,
    trackGroups = [],
    label = "세트리스트",
}) {
    const insertedIds = useEditorState({
        editor,
        selector: ({ editor }) => {
            const ids = [];

            editor?.state.doc.descendants((node) => {
                if (node.type.name === "trackReview") {
                    ids.push(node.attrs.blockId);
                }
            });

            return ids;
        },
    }) ?? [];

    if (!editor) return null;

    // 이미 추가된 곡의 감상 위치로 이동
    const moveToTrack = (blockId) => {
        let position = null;

        editor.state.doc.descendants((node, pos) => {
            if (
                node.type.name === "trackReview" &&
                node.attrs.blockId === blockId
            ) {
                position = pos + 2;
                return false;
            }
        });

        if (position !== null) {
            editor.chain()
                .focus()
                .setTextSelection(position)
                .scrollIntoView()
                .run();
        }
    };

    // 개별 곡 삽입
    const insertTrack = (track) => {
        const blockId = getTrackReviewBlockId(track);

        if (!blockId) return;

        if (insertedIds.includes(blockId)) {
            moveToTrack(blockId);
            return;
        }

        editor.chain()
            .focus()
            .insertTrackReview(track)
            .run();
    };

    // 아직 삽입하지 않은 곡 전체 삽입
    const insertAllTracks = (tracks) => {
        const nodes = tracks
            .filter((track) => {
                const blockId = getTrackReviewBlockId(track);

                return blockId && !insertedIds.includes(blockId);
            })
            .map((track) => ({
                type: "trackReview",
                attrs: {
                    ...track,
                    blockId: getTrackReviewBlockId(track),
                },
                content: [
                    {
                        type: "paragraph",
                    },
                ],
            }));

        if (nodes.length === 0) return;

        const { $from } = editor.state.selection;

        const position =
            $from.depth > 0
                ? $from.after(1)
                : $from.pos;

        editor.chain()
            .focus()
            .insertContentAt(position, nodes)
            .run();
    };

    return (
        <aside className="track-picker">
            <h3>{label}</h3>

            {trackGroups.length === 0 && (
                <p>등록된 곡 정보가 없습니다.</p>
            )}

            {trackGroups.map((group) => (
                <section
                    key={group.id}
                    className="track-picker-group"
                >
                    <div className="track-picker-group-header">
                        <strong>{group.label}</strong>

                        <button
                            type="button"
                            onClick={() =>
                                insertAllTracks(group.tracks)
                            }
                            disabled={
                                group.tracks.length === 0 ||
                                group.tracks.every((track) =>
                                    insertedIds.includes(
                                        getTrackReviewBlockId(track)
                                    )
                                )
                            }
                        >
                            전체 삽입
                        </button>
                    </div>

                    {group.tracks.map((track) => {
                        const blockId = getTrackReviewBlockId(track);
                        const inserted =
                            insertedIds.includes(blockId);

                        return (
                            <button
                                type="button"
                                key={blockId}
                                className={
                                    `track-picker-item ${
                                        inserted ? "inserted" : ""
                                    }`
                                }
                                onClick={() => insertTrack(track)}
                            >
                                <span className="track-picker-number">
                                    {String(track.trackNumber)
                                        .padStart(2, "0")}
                                </span>

                                <span className="track-picker-title">
                                    {track.songTitle}
                                </span>

                                {inserted
                                    ? <Check size={16} />
                                    : <Plus size={16} />
                                }
                            </button>
                        );
                    })}

                    {group.tracks.length === 0 && (
                        <p>곡 정보가 없습니다.</p>
                    )}
                </section>
            ))}
        </aside>
    );
}