import { LoaderCircle } from "lucide-react";
import "./Status.css";

// 로딩
export default function Loading({ message = "불러오는 중..." }) {
    return (
        <div className="status-message" role="status">
            <LoaderCircle className="loading-icon" size={28} />
            <p>{message}</p>
        </div>
    );
}