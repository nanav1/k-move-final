import { Routes, Route } from "react-router-dom";

// 공통 레이아웃
import MainLayout from "../layouts/MainLayout";
import AdminLayout from "../layouts/AdminLayout";
import AdminActionLogsPage from "../pages/admin/AdminActionLogsPage";


// SCR-001 메인 화면
import HomePage from "../pages/home/HomePage";
// SCR-002 음악 정보 검색 화면
import SearchPage from "../pages/music/SearchPage";
// SCR-003 아티스트 상세 화면
import ArtistDetailPage from "../pages/music/ArtistDetailPage";
// SCR-004 앨범 상세 화면
import AlbumDetailPage from "../pages/music/AlbumDetailPage";
// SCR-005 곡 상세 화면
import SongDetailPage from "../pages/music/SongDetailPage";
// SCR-007 공연 상세 화면
import ConcertDetailPage from "../pages/concert/ConcertDetailPage";
// SCR-008 공연 후기 작성·수정 화면
import ConcertReviewEditor from "../pages/review/ConcertReviewEditor";
// SCR-009 음악 감상 작성·수정 화면
import MusicReviewEditor from "../pages/review/MusicReviewEditor";
// SCR-010 기록 상세 화면
import ReviewDetailPage from "../pages/review/ReviewDetailPage";
// SCR-011 마이페이지
import MyPage from "../pages/mypage/MyPage";
// SCR-014 회원가입 화면
import SignupPage from "../pages/auth/SignupPage";
// SCR-015 로그인 화면
import LoginPage from "../pages/auth/LoginPage";
// SCR-016 회원 정보 관리 화면
import ProfileSettingsPage from "../pages/mypage/ProfileSettingsPage";
// SCR-017 관리자 대시보드
import AdminDashboard from "../pages/admin/AdminDashboard";
// SCR-018 관리자 회원 관리 화면
import AdminUsersPage from "../pages/admin/AdminUsersPage";
// SCR-019 관리자 게시글 관리 화면
import AdminReviewsPage from "../pages/admin/AdminReviewsPage";
// SCR-020 관리자 공연 관리 화면
import AdminConcertsPage from "../pages/admin/AdminConcertsPage";
// SCR-024 아티스트별 공연 목록 화면
import ArtistConcertsPage from "../pages/concert/ArtistConcertsPage";
// SCR-025 아티스트별 앨범 목록 화면
import ArtistAlbumsPage from "../pages/music/ArtistAlbumsPage";

import ProtectedRoute from "./ProtectedRoute";

export default function AppRoutes() {
    return (
        <Routes>

            {/* 공통레이아웃 */}
            <Route element={<MainLayout />}>
                {/* SCR-001 메인 화면 */}
                <Route path="/" element={<HomePage />} />
                {/* SCR-002 음악 정보 검색 화면 */}
                <Route path="/search" element={<SearchPage />} />
                {/* SCR-003 아티스트 상세 화면 */}
                <Route path="/artists/:artistId" element={<ArtistDetailPage />} />
                {/* SCR-004 앨범 상세 화면 */}
                <Route path="/albums/:albumId" element={<AlbumDetailPage />} />
                {/* SCR-005 곡 상세 화면 */}
                <Route path="/songs/:songId" element={<SongDetailPage />} />
                {/* SCR-007 공연 상세 화면 */}
                <Route path="/concerts/:concertId" element={<ConcertDetailPage />} />

                {/* 새로추가함 */}
                {/* SCR-007 외부 공연 상세 화면 */}
                <Route path="/concerts/external/:setlistId" element={<ConcertDetailPage />} />

                {/* SCR-010 기록 상세 화면 */}
                <Route path="/reviews/:reviewId" element={<ReviewDetailPage />} />

                {/* SCR-014 회원가입 화면 */}
                <Route path="/signup" element={<SignupPage />} />

                {/* SCR-015 로그인 화면 */}
                <Route path="/login" element={<LoginPage />} />

                {/* SCR-024 아티스트별 공연 목록 화면 */}
                <Route path="/artists/:artistId/concerts" element={<ArtistConcertsPage />} />
                {/* SCR-025 아티스트별 앨범 목록 화면 */}
                <Route path="/artists/:artistId/albums" element={<ArtistAlbumsPage />} />

                {/* 회원 전용 화면 */}
                <Route element={<ProtectedRoute />}>

                    {/* SCR-008 공연 후기 작성, 수정 화면 */}
                    <Route path="/reviews/concert/write" element={<ConcertReviewEditor />} />
                    <Route path="/reviews/concert/:reviewId/edit" element={<ConcertReviewEditor />} />

                    {/* SCR-009 음악 감상 작성, 수정 화면 */}
                    <Route path="/reviews/music/write" element={<MusicReviewEditor />} />
                    <Route path="/reviews/music/:reviewId/edit" element={<MusicReviewEditor />} />

                    {/* SCR-011 마이페이지 */}
                    <Route path="/mypage" element={<MyPage />} />

                    {/* SCR-016 회원 정보 관리 화면 */}
                    <Route path="/mypage/settings" element={<ProfileSettingsPage />} />

                </Route>



                <Route path="*" element={<h1>404</h1>} />
            </Route>

            {/* 관리자 공통레이아웃 */}
            <Route path="/admin" element={<AdminLayout />}>
                {/* SCR-017 관리자 대시보드 */}
                <Route index element={<AdminDashboard />} />
                {/* SCR-018 관리자 회원 관리 화면 */}
                <Route path="users" element={<AdminUsersPage />} />
                {/* SCR-019 관리자 게시글 관리 화면 */}
                <Route path="reviews" element={<AdminReviewsPage />} />
                <Route path="action-logs" element={<AdminActionLogsPage />} />
                {/* SCR-020 관리자 공연 관리 화면 */}
                <Route path="concerts" element={<AdminConcertsPage />} />
                {/* SCR-020 공연 등록, 수정은 SCR-007 공연상세 재사용 */}
                <Route path="concerts/new" element={<ConcertDetailPage mode="create" />} />
                <Route path="concerts/:concertId/edit" element={<ConcertDetailPage mode="edit" />} />

                <Route path="*" element={<h1>404</h1>} />
            </Route>
        </Routes>
    );
}