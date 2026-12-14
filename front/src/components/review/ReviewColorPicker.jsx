import { useState, useEffect, useRef } from "react";
import { ChevronDown } from "lucide-react";

const colors = [
    "#000000", "#333333", "#666666", "#999999",
    "#bfbfbf", "#dddddd", "#eeeeee", "#ffffff",

    "#ff0000", "#ff9900", "#ffff00", "#00cc00",
    "#00ffff", "#0000ff", "#9900ff", "#ff00ff",

    "#f4cccc", "#fce5cd", "#fff2cc", "#d9ead3",
    "#d0e0e3", "#c9daf8", "#d9d2e9", "#ead1dc",

    "#ea9999", "#f9cb9c", "#ffe599", "#b6d7a8",
    "#a2c4c9", "#a4c2f4", "#b4a7d6", "#d5a6bd",

    "#e06666", "#f6b26b", "#ffd966", "#93c47d",
    "#76a5af", "#6d9eeb", "#8e7cc3", "#c27ba0",

    "#cc0000", "#e69138", "#f1c232", "#6aa84f",
    "#45818e", "#3c78d8", "#674ea7", "#a64d79",

    "#990000", "#b45f06", "#bf9000", "#38761d",
    "#134f5c", "#1155cc", "#351c75", "#741b47",

    "#660000", "#783f04", "#7f6000", "#274e13",
    "#0c343d", "#1c4587", "#20124d", "#4c1130",
];

export default function ReviewColorPicker({
    editor,
    currentColor,
}) {
    const [isOpen, setIsOpen] = useState(false);
    const pickerRef = useRef(null);

    // 외부 클릭 시 팔레트 닫기
    useEffect(() => {
        const handleOutsideClick = (event) => {
            if (!pickerRef.current?.contains(event.target)) {
                setIsOpen(false);
            }
        };

        document.addEventListener(
            "mousedown",
            handleOutsideClick
        );

        return () => {
            document.removeEventListener(
                "mousedown",
                handleOutsideClick
            );
        };
    }, []);

    // 색상 적용
    const selectColor = (color) => {
        editor.chain()
            .focus()
            .setColor(color)
            .run();

        setIsOpen(false);
    };

    return (
        <div
            className="review-color-picker"
            ref={pickerRef}
        >
            <button
                type="button"
                className="review-color-trigger"
                title="글자색"
                aria-label="글자색"
                aria-expanded={isOpen}
                onMouseDown={(e) => e.preventDefault()}
                onClick={() => setIsOpen(!isOpen)}
            >
                <span className="review-color-symbol">
                    A
                    <span
                        className="review-color-indicator"
                        style={{
                            backgroundColor:
                                currentColor || "#000000",
                        }}
                    />
                </span>

                <ChevronDown size={12} />
            </button>

            {isOpen && (
                <div className="review-color-palette">
                    <div className="review-color-heading">
                        글자색
                    </div>

                    <div className="review-color-grid">
                        {colors.map((color) => (
                            <button
                                type="button"
                                key={color}
                                title={color}
                                aria-label={`글자색 ${color}`}
                                className="review-color-swatch"
                                style={{
                                    backgroundColor: color,
                                }}
                                onMouseDown={(e) =>
                                    e.preventDefault()
                                }
                                onClick={() =>
                                    selectColor(color)
                                }
                            />
                        ))}
                    </div>
                </div>
            )}
        </div>
    );
}