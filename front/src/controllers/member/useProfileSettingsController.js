import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { useAuth } from "../../contexts/AuthContext";
import * as memberApi from "../../api/memberApi";

import {
    validateNickname,
    validatePasswordChange,
    validateProfileImage
} from "../../models/member/memberModel";

export function useProfileSettingsController() {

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

    // 회원 탈퇴
    const [deleteOpen, setDeleteOpen] = useState(false);
    const [deletePassword, setDeletePassword] = useState("");
    const [deleteConfirm, setDeleteConfirm] = useState(false);

    // 요청 및 메시지 상태
    const [loading, setLoading] = useState("");
    const [message, setMessage] = useState({});


    // 결과 메시지 표시
    function showMessage(key, text) {

        setMessage(prev => ({
            ...prev,
            [key]: text
        }));
    }


    // 공통 API 요청 처리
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


    // 닉네임 입력
    function handleNicknameChange(e) {

        setNickname(e.target.value);
        showMessage("nickname", "");
    }


    // 닉네임 변경
    async function handleNickname() {

        const value = nickname.trim();
        const error = validateNickname(value);

        if (error) {
            showMessage("nickname", error);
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


    // 비밀번호 입력
    function handlePasswordChange(e) {

        const { name, value } = e.target;

        setPassword(prev => ({
            ...prev,
            [name]: value
        }));

        showMessage("password", "");
    }


    // 비밀번호 변경
    async function handleChangePassword() {

        const error = validatePasswordChange(password);

        if (error) {
            showMessage("password", error);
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


    // 프로필 사진 변경
    async function handleProfileImage(e) {

        const file = e.target.files[0];

        e.target.value = "";

        if (!file || loading) return;

        const error = validateProfileImage(file);

        if (error) {
            showMessage("profile", error);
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


    // 회원 탈퇴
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


    // View에서 사용할 상태 및 함수
    return {
        user,
        nickname,
        password,
        deleteOpen,
        deletePassword,
        deleteConfirm,
        loading,
        message,
        setDeletePassword,
        setDeleteConfirm,
        handleNicknameChange,
        handleNickname,
        handlePasswordChange,
        handleChangePassword,
        handleProfileImage,
        handleDeleteProfileImage,
        handleDelete,
        handleDeleteOpenChange
    };
}
