import { Inbox } from "lucide-react";
import "./Status.css";

// 데이터 없음 / データなし
export default function EmptyState({
    message = "표시할 데이터가 없습니다."
}) {
    return (
        <div className="status-message">
            <Inbox size={28} />
            <p>{message}</p>
        </div>
    );
}