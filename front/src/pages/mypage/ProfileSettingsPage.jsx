
import { useState, useRef } from "react";
import { Link, useNavigate } from "react-router-dom";
import { ArrowLeft, CircleUserRound } from "lucide-react";
import { Dialog } from "radix-ui";
import { useAuth } from "../../contexts/AuthContext";
import * as memberApi from "../../api/memberApi";

import "./ProfileSettingsPage.css";

// SCR-016 회원 정보 관리 화면
export default function ProfileSettingsPage() {

    const navigate = useNavigate();
    const { user, setUser } = useAuth();

    // 닉네임
    const [nickname, setNickname] = useState(user.nickname);

    // 비밀번호
    const [password, setPassword] = useState({
        currentPassword: "",
        newPassword: "",
        passwordConfirm: ""
    });

    // 프로필 사진 입력 참조
    const fileRef = useRef(null);

    // 회원 탈퇴
    const [deleteOpen, setDeleteOpen] = useState(false);
    const [deletePassword, setDeletePassword] = useState("");
    const [deleteConfirm, setDeleteConfirm] = useState(false);

    // 요청 처리 상태
    const [loading, setLoading] = useState("");

    // 항목별 결과 메시지
    const [message, setMessage] = useState({});

    // 결과 메시지 표시
    function showMessage(key, text) {
        setMessage(prev => ({
            ...prev,
            [key]: text
        }));
    }

    // API 요청
    async function handleRequest(key, request, onSuccess) {

        if (loading) return;

        setLoading(key);
        showMessage(key, "");

        try {
            const response = await request();

            if (response.success) {
                await onSuccess(response.data);
            } else {
                showMessage(
                    key,
                    response.message || "요청에 실패했습니다."
                );
            }

        } catch (err) {
            showMessage(
                key,
                err.response?.data?.message ||
                err.message ||
                "요청 처리에 실패했습니다."
            );
        } finally {
            setLoading("");
        }
    }

    // 회원 정보 갱신
    async function refreshUser() {
        const response = await memberApi.getMe();

        if (!response.success || !response.data) {
            throw new Error("회원 정보 갱신에 실패했습니다.");
        }

        setUser(response.data);
    }

    // 닉네임 변경
    async function handleNickname() {

        const value = nickname.trim();

        if (value.length < 2 || value.length > 20) {
            showMessage(
                "nickname",
                "닉네임은 2~20자로 입력해주세요."
            );
            return;
        }

        await handleRequest(
            "nickname",
            () => memberApi.updateMe({ nickname: value }),
            () => {
                setUser(prev => ({
                    ...prev,
                    nickname: value
                }));

                setNickname(value);

                showMessage(
                    "nickname",
                    "닉네임이 변경되었습니다."
                );
            }
        );
    }



    // 비밀번호 변경
    function handlePasswordChange(e) {

        const { name, value } = e.target;

        setPassword(prev => ({
            ...prev,
            [name]: value
        }));

        showMessage("password", "");
    }

    async function handleChangePassword() {

        if (!password.currentPassword) {
            showMessage(
                "password",
                "현재 비밀번호를 입력해주세요."
            );
            return;
        }

        if (password.newPassword.length < 8) {
            showMessage(
                "password",
                "새 비밀번호는 8자 이상이어야 합니다."
            );
            return;
        }

        if (password.newPassword !== password.passwordConfirm) {
            showMessage(
                "password",
                "새 비밀번호가 일치하지 않습니다."
            );
            return;
        }

        await handleRequest(
            "password",
            () => memberApi.changePassword({
                currentPassword: password.currentPassword,
                newPassword: password.newPassword
            }),
            () => {
                setPassword({
                    currentPassword: "",
                    newPassword: "",
                    passwordConfirm: ""
                });

                showMessage(
                    "password",
                    "비밀번호가 변경되었습니다."
                );
            }
        );
    }

    // 프로필 사진 관리
    async function handleProfileImage(e) {

        const file = e.target.files[0];

        e.target.value = "";

        if (!file || loading) return;

        // 이미지 형식
        const allowedTypes = [
            "image/jpeg",
            "image/png",
            "image/webp"
        ];

        if (!allowedTypes.includes(file.type)) {
            showMessage(
                "profile",
                "지원하지 않는 이미지 형식입니다."
            );
            return;
        }

        if (file.size > 5 * 1024 * 1024) {
            showMessage(
                "profile",
                "이미지는 최대 5MB까지 등록할 수 있습니다."
            );
            return;
        }

        const formData = new FormData();
        formData.append("file", file);

        await handleRequest(
            "profile",
            () => memberApi.updateProfileImage(formData),
            async () => {
                await refreshUser();

                showMessage(
                    "profile",
                    "프로필 사진이 변경되었습니다."
                );
            }
        );
    }

    // 프로필 사진 삭제
    async function handleDeleteProfileImage() {

        await handleRequest(
            "profile",
            () => memberApi.deleteProfileImage(),
            async () => {
                await refreshUser();

                showMessage(
                    "profile",
                    "프로필 사진이 삭제되었습니다."
                );
            }
        );
    }


    // --------------------------------------------------
    // 회원 탈퇴
    // --------------------------------------------------

    async function handleDelete() {

        if (!deleteConfirm || !deletePassword) return;

        await handleRequest(
            "delete",
            () => memberApi.deleteMe({
                currentPassword: deletePassword
            }),
            () => {
                setDeleteOpen(false);
                setDeletePassword("");
                setDeleteConfirm(false);

                setUser(null);

                navigate("/", { replace: true });
            }
        );
    }

    // 탈퇴 모달 상태 변경
    function handleDeleteOpenChange(open) {

        if (loading) return;

        setDeleteOpen(open);
        setDeletePassword("");
        setDeleteConfirm(false);

        showMessage("delete", "");
    }


    return (
        <section className="settings-page">

            {/* 마이페이지 이동 */}
            <Link to="/mypage" className="settings-back">
                <ArrowLeft size={18} />
                마이페이지
            </Link>

            <h1>회원 정보 관리</h1>


            {/* 프로필 사진 */}
            <section className="settings-card">

                <h2>프로필 사진</h2>

                <div className="settings-profile">

                    {user.profileImageUrl ? (
                        <img
                            className="settings-avatar"
                            src={user.profileImageUrl}
                            alt="프로필 사진"
                        />
                    ) : (
                        <CircleUserRound size={80} />
                    )}

                    <div className="settings-profile-info">

                        <div className="settings-actions">

                            <input
                                ref={fileRef}
                                type="file"
                                accept=".jpg,.jpeg,.png,.webp"
                                onChange={handleProfileImage}
                                disabled={!!loading}
                                hidden
                            />

                            <button
                                type="button"
                                className="settings-button"
                                onClick={() => fileRef.current.click()}
                                disabled={!!loading}
                            >
                                {loading === "profile"
                                    ? "처리 중..."
                                    : "사진 변경"}
                            </button>

                            <button
                                type="button"
                                className="settings-button"
                                onClick={handleDeleteProfileImage}
                                disabled={
                                    !!loading || !user.profileImageUrl
                                }
                            >
                                삭제
                            </button>

                        </div>

                        <p className="settings-guide">
                            JPG, JPEG, PNG, WebP / 최대 5MB
                        </p>

                    </div>
                </div>

                {message.profile && (
                    <p className="settings-message" role="status">
                        {message.profile}
                    </p>
                )}

            </section>


            {/* 기본 회원 정보 */}
            <section className="settings-card">

                <h2>기본 정보</h2>

                <div className="settings-field">

                    <label htmlFor="email">이메일</label>

                    <input
                        id="email"
                        type="email"
                        value={user.email}
                        readOnly
                    />

                </div>

                <div className="settings-field">

                    <label htmlFor="nickname">닉네임</label>

                    <div className="settings-input-row">

                        <input
                            id="nickname"
                            type="text"
                            value={nickname}
                            onChange={e => {
                                setNickname(e.target.value);
                                showMessage("nickname", "");
                            }}
                            maxLength={20}
                            disabled={!!loading}
                        />

                        <button
                            type="button"
                            className="settings-button primary"
                            onClick={handleNickname}
                            disabled={
                                !!loading ||
                                nickname.trim() === user.nickname
                            }
                        >
                            {loading === "nickname"
                                ? "처리 중..."
                                : "변경"}
                        </button>

                    </div>

                    {message.nickname && (
                        <p className="settings-message" role="status">
                            {message.nickname}
                        </p>
                    )}

                </div>

            </section>


            {/* 비밀번호 변경 */}
            <section className="settings-card">

                <h2>비밀번호 변경</h2>

                <div className="settings-field">

                    <label htmlFor="currentPassword">
                        현재 비밀번호
                    </label>

                    <input
                        id="currentPassword"
                        name="currentPassword"
                        type="password"
                        autoComplete="current-password"
                        value={password.currentPassword}
                        onChange={handlePasswordChange}
                        disabled={!!loading}
                    />

                </div>

                <div className="settings-field">

                    <label htmlFor="newPassword">
                        새 비밀번호
                    </label>

                    <input
                        id="newPassword"
                        name="newPassword"
                        type="password"
                        placeholder="8자 이상"
                        autoComplete="new-password"
                        value={password.newPassword}
                        onChange={handlePasswordChange}
                        disabled={!!loading}
                    />

                </div>

                <div className="settings-field">

                    <label htmlFor="passwordConfirm">
                        새 비밀번호 확인
                    </label>

                    <input
                        id="passwordConfirm"
                        name="passwordConfirm"
                        type="password"
                        autoComplete="new-password"
                        value={password.passwordConfirm}
                        onChange={handlePasswordChange}
                        disabled={!!loading}
                    />

                </div>

                {message.password && (
                    <p className="settings-message" role="status">
                        {message.password}
                    </p>
                )}

                <div className="settings-actions right">

                    <button
                        type="button"
                        className="settings-button primary"
                        onClick={handleChangePassword}
                        disabled={!!loading}
                    >
                        {loading === "password"
                            ? "처리 중..."
                            : "비밀번호 변경"}
                    </button>

                </div>

            </section>


            {/* 회원 탈퇴 */}
            <section className="settings-card">

                <h2>회원 탈퇴</h2>

                <p className="settings-guide">
                    회원 탈퇴 시 계정 및 개인 기록이 삭제됩니다.
                </p>

                <Dialog.Root
                    open={deleteOpen}
                    onOpenChange={handleDeleteOpenChange}
                >

                    <div className="settings-actions right">

                        <Dialog.Trigger asChild>

                            <button
                                type="button"
                                className="settings-button danger"
                                disabled={!!loading}
                            >
                                회원 탈퇴
                            </button>

                        </Dialog.Trigger>

                    </div>

                    <Dialog.Portal>

                        <Dialog.Overlay
                            className="settings-overlay"
                        />

                        <Dialog.Content
                            className="settings-dialog"
                        >

                            <Dialog.Title>
                                회원 탈퇴 확인
                            </Dialog.Title>

                            <Dialog.Description
                                className="settings-guide"
                            >
                                계정과 개인 기록이 삭제되며
                                복구할 수 없습니다.
                            </Dialog.Description>

                            <div className="settings-field">

                                <label htmlFor="deletePassword">
                                    현재 비밀번호
                                </label>

                                <input
                                    id="deletePassword"
                                    type="password"
                                    autoComplete="current-password"
                                    value={deletePassword}
                                    onChange={e =>
                                        setDeletePassword(e.target.value)
                                    }
                                    disabled={!!loading}
                                />

                            </div>

                            <label className="settings-confirm">

                                <input
                                    type="checkbox"
                                    checked={deleteConfirm}
                                    onChange={e =>
                                        setDeleteConfirm(e.target.checked)
                                    }
                                    disabled={!!loading}
                                />

                                위 내용을 확인했으며
                                탈퇴에 동의합니다.

                            </label>

                            {message.delete && (
                                <p
                                    className="settings-message"
                                    role="alert"
                                >
                                    {message.delete}
                                </p>
                            )}

                            <div className="settings-actions right">

                                <Dialog.Close asChild>

                                    <button
                                        type="button"
                                        className="settings-button"
                                        disabled={!!loading}
                                    >
                                        취소
                                    </button>

                                </Dialog.Close>

                                <button
                                    type="button"
                                    className="settings-button danger"
                                    onClick={handleDelete}
                                    disabled={
                                        !!loading ||
                                        !deleteConfirm ||
                                        !deletePassword
                                    }
                                >
                                    {loading === "delete"
                                        ? "처리 중..."
                                        : "탈퇴"}
                                </button>

                            </div>

                        </Dialog.Content>

                    </Dialog.Portal>

                </Dialog.Root>

            </section>

        </section>
    );
}
