import { useEditor, EditorContent, useEditorState } from "@tiptap/react";

import StarterKit from "@tiptap/starter-kit";
import Image from "@tiptap/extension-image";
import TextAlign from "@tiptap/extension-text-align";
import { TextStyle, FontSize, Color } from "@tiptap/extension-text-style";

import TrackReviewNode from "./extensions/TrackReviewNode";
import TrackReviewPicker from "./TrackReviewPicker";

import ReviewColorPicker from "./ReviewColorPicker";
import ReviewImagePicker from "./ReviewImagePicker";

import { Placeholder } from "@tiptap/extensions";

import {
    Bold,
    Italic,
    Underline,
    Strikethrough,
    AlignLeft,
    AlignCenter,
    AlignRight,
    List,
    ListOrdered,
    Undo,
    Redo,
} from "lucide-react";

import "./ReviewEditor.css";

// 선택 가능한 글자 크기
const fontSizes = [
    8, 9, 10, 11, 12, 14, 16,
    18, 20, 24, 28, 32, 36, 48,
];

export default function ReviewEditor({
    initialContent = "",
    onChange,
    trackGroups = null,
    trackLabel = "세트리스트",
    placeholder = "자유롭게 기록해 보세요.\n自分にしか出せない色で♪",
}) {
    // Tiptap 편집기 설정
    const editor = useEditor({
        extensions: [
            StarterKit,

            Image.configure({
                resize: {
                    enabled: true,
                    directions: [
                        "top-left",
                        "top-right",
                        "bottom-left",
                        "bottom-right",
                    ],
                    minWidth: 50,
                    minHeight: 50,
                    alwaysPreserveAspectRatio: true,
                },
            }),

            TextStyle,
            FontSize,
            Color,

            TextAlign.configure({
                types: ["heading", "paragraph"],
                defaultAlignment: "left",
            }),

            TrackReviewNode,
            Placeholder.configure({
                placeholder,
                showOnlyWhenEditable: true,
                showOnlyCurrent: false,
            }),
        ],

        content: initialContent,

        onUpdate: ({ editor }) => {
            onChange?.(editor.getJSON());
        },
    });

    // 현재 커서 위치의 글자 크기 및 색상
    const textStyle = useEditorState({
        editor,
        selector: ({ editor }) => ({
            fontSize:
                editor?.getAttributes("textStyle").fontSize || "",
            color:
                editor?.getAttributes("textStyle").color || "",

            bold: editor?.isActive("bold"),
            italic: editor?.isActive("italic"),
            underline: editor?.isActive("underline"),
            strike: editor?.isActive("strike"),

            alignLeft: editor?.isActive({ textAlign: "left" }),
            alignCenter: editor?.isActive({ textAlign: "center" }),
            alignRight: editor?.isActive({ textAlign: "right" }),

            bulletList: editor?.isActive("bulletList"),
            orderedList: editor?.isActive("orderedList"),
        }),
    });

    if (!editor) return null;

    // 편집기 도구 목록
    const tools = [
        // 글자 서식
        [Bold, "굵게",
            () => editor.chain().focus().toggleBold().run(),
            textStyle?.bold],

        [Italic, "기울임",
            () => editor.chain().focus().toggleItalic().run(),
            textStyle?.italic],

        [Underline, "밑줄",
            () => editor.chain().focus().toggleUnderline().run(),
            textStyle?.underline],

        [Strikethrough, "취소선",
            () => editor.chain().focus().toggleStrike().run(),
            textStyle?.strike],

        // 문단 정렬
        [AlignLeft, "왼쪽 정렬",
            () => editor.chain().focus().setTextAlign("left").run(),
            textStyle?.alignLeft],

        [AlignCenter, "가운데 정렬",
            () => editor.chain().focus().setTextAlign("center").run(),
            textStyle?.alignCenter],

        [AlignRight, "오른쪽 정렬",
            () => editor.chain().focus().setTextAlign("right").run(),
            textStyle?.alignRight],

        // 목록
        [List, "글머리 목록",
            () => editor.chain().focus().toggleBulletList().run(),
            textStyle?.bulletList],

        [ListOrdered, "번호 목록",
            () => editor.chain().focus().toggleOrderedList().run(),
            textStyle?.orderedList],

        // 실행 취소 및 다시 실행
        [Undo, "실행 취소",
            () => editor.chain().focus().undo().run()],

        [Redo, "다시 실행",
            () => editor.chain().focus().redo().run()],
    ];

    return (
        <div className="review-editor-layout">
            <div className="review-editor">

                {/* 편집 도구 모음 */}
                <div className="review-editor-toolbar">

                    {/* 글자 크기 */}
                    <select
                        className="review-editor-font-size"
                        aria-label="글자 크기"
                        value={textStyle?.fontSize || "12pt"}
                        onChange={(e) => {
                            editor.chain()
                                .focus()
                                .setFontSize(e.target.value)
                                .run();
                        }}
                    >
                        {fontSizes.map((size) => (
                            <option key={size} value={`${size}pt`}>
                                {size}
                            </option>
                        ))}
                    </select>

                    {/* 글자 색상 */}
                    <ReviewColorPicker
                        editor={editor}
                        currentColor={textStyle?.color}
                    />

                    {/* 글자 서식 및 문단 편집 */}
                    {tools.map(([Icon, label, action, active]) => (
                        <button
                            key={label}
                            type="button"
                            title={label}
                            aria-label={label}
                            aria-pressed={active}
                            className={active ? "is-active" : ""}
                            onMouseDown={(e) => e.preventDefault()}
                            onClick={action}
                        >
                            <Icon size={18} />
                        </button>
                    ))}
                    {/* 사진 첨부 */}
                    <ReviewImagePicker editor={editor} />
                </div>

                {/* 본문 편집 영역 */}
                <EditorContent editor={editor} />
            </div>

            {/* 세트리스트 및 앨범 수록곡 목록 */}
            {trackGroups !== null && (
                <TrackReviewPicker
                    editor={editor}
                    trackGroups={trackGroups}
                    label={trackLabel}
                />
            )}
        </div>
    );
}