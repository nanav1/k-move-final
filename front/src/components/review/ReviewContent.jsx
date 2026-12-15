import { useEffect } from "react";
import { useEditor, EditorContent } from "@tiptap/react";

import { createReviewExtensions } from
    "./extensions/reviewExtensions";

import "./ReviewEditor.css";
import "./ReviewContent.css";


// 후기 본문 읽기 전용 컴포넌트
export default function ReviewContent({
    content = null,
}) {

    const editor = useEditor({
        extensions: createReviewExtensions({
            editable: false,
        }),

        content: content ?? "",

        editable: false,
    });


    // 조회된 후기 본문 반영
    useEffect(() => {

        if (!editor) return;

        editor.commands.setContent(
            content ?? "",
            {
                emitUpdate: false,
            }
        );

    }, [editor, content]);


    if (!editor) return null;


    return (
        <div className="review-content-view">
            <EditorContent editor={editor} />
        </div>
    );
}