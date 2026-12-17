import { Link } from "react-router-dom";
import { CircleUserRound } from "lucide-react";
import { Tabs } from "radix-ui";

import { useAuth } from "../../contexts/AuthContext";

import { useArchiveController } from
    "../../controllers/member/useArchiveController";

import ArchiveStats from "./ArchiveStats";
import ArchiveUpcoming from "./ArchiveUpcoming";
import MyRecords from "./MyRecords";
import FavoriteArtists from "./FavoriteArtists";

import "./MyPage.css";


// SCR-011 마이페이지
export default function MyPage() {

    const { user } = useAuth();


    // 개인 활동 통계 및 예정 일정
    const {
        stats,
        statsLoading,
        statsError,
        retryStats,

        upcoming,
        upcomingLoading,
        upcomingError,
        retryUpcoming

    } = useArchiveController();

    if (!user) return null;


    return (
        <section className="mypage">

            {/* 회원 정보 */}
            <section className="mypage-profile">

                {user.profileImageUrl ? (

                    <img
                        className="mypage-avatar"
                        src={user.profileImageUrl}
                        alt="프로필 사진"
                    />

                ) : (

                    <CircleUserRound size={64} />

                )}

                <div className="mypage-user">

                    <strong>{user.nickname}</strong>

                    <span>{user.email}</span>

                </div>

                <Link
                    to="/mypage/settings"
                    className="mypage-settings-button"
                >
                    회원 정보 관리
                </Link>

            </section>


            {/* 개인 활동 통계 */}
            <ArchiveStats
                stats={stats}
                loading={statsLoading}
                error={statsError}
                onRetry={retryStats}
            />


            {/* 다가오는 공연 및 예매 */}
            <ArchiveUpcoming
                upcoming={upcoming}
                loading={upcomingLoading}
                error={upcomingError}
                onRetry={retryUpcoming}
            />


            {/* 기록 및 관심 아티스트 관리 */}
            <Tabs.Root
                className="mypage-tabs"
                defaultValue="records"
            >

                <Tabs.List
                    className="mypage-tab-list"
                    aria-label="마이페이지 관리"
                >

                    <Tabs.Trigger
                        value="records"
                        className="mypage-tab"
                    >
                        나의 기록
                    </Tabs.Trigger>

                    <Tabs.Trigger
                        value="favorites"
                        className="mypage-tab"
                    >
                        관심 아티스트
                    </Tabs.Trigger>

                </Tabs.List>


                {/* 나의 기록 */}
                <Tabs.Content
                    value="records"
                    className="mypage-tab-content"
                >
                    <MyRecords />
                </Tabs.Content>


                {/* 관심 아티스트 */}
                <Tabs.Content
                    value="favorites"
                    className="mypage-tab-content"
                >
                    <FavoriteArtists />
                </Tabs.Content>

            </Tabs.Root>

        </section>
    );
}