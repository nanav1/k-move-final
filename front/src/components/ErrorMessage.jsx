import { CircleAlert } from "lucide-react";
import "./Status.css";

// 에러 표시 / エラー表示
export default function ErrorMessage({
    message = "데이터를 불러오지 못했습니다.",
    onRetry
}) {
    return (
        <div className="status-message" role="alert">
            <CircleAlert size={28} />
            <p>{message}</p>

            {onRetry && (
                <button
                    className="retry-button"
                    onClick={onRetry}
                >
                    다시 시도
                </button>
            )}
        </div>
    );
}