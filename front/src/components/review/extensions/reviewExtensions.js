import StarterKit from "@tiptap/starter-kit";
import Image from "@tiptap/extension-image";
import TextAlign from "@tiptap/extension-text-align";

import {
    TextStyle,
    FontSize,
    Color,
} from "@tiptap/extension-text-style";

import { Placeholder } from "@tiptap/extensions";

import TrackReviewNode from "./TrackReviewNode";


// 후기 편집기 및 뷰어 공통 확장 설정
export function createReviewExtensions({
    editable = true,
    placeholder = "",
} = {}) {

    const extensions = [
        StarterKit,

        Image.configure({
            resize: editable
                ? {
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
                }
                : false,
        }),

        TextStyle,
        FontSize,
        Color,

        TextAlign.configure({
            types: ["heading", "paragraph"],
            defaultAlignment: "left",
        }),

        TrackReviewNode,
    ];


    // 작성 화면에서만 플레이스홀더 사용
    if (editable) {
        extensions.push(
            Placeholder.configure({
                placeholder,
                showOnlyWhenEditable: true,
                showOnlyCurrent: false,
            })
        );
    }

    return extensions;
}