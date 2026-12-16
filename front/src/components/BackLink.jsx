import { Link } from "react-router-dom";
import { ArrowLeft } from "lucide-react";
import "./BackLink.css";

// 공통 페이지 이동 링크
export default function BackLink({ to, children }) {

    if (!to) return null;

    return (
        <Link to={to} className="back-link">
            <ArrowLeft size={16} />
            {children}
        </Link>
    );
}