// 닉네임 검증
export function validateNickname(nickname) {

    const value = nickname.trim();

    if (value.length < 2 || value.length > 20) {
        return "닉네임은 2~20자로 입력해주세요.";
    }

    return "";
}


// 비밀번호 변경 검증
export function validatePasswordChange(password) {

    if (!password.currentPassword) {
        return "현재 비밀번호를 입력해주세요.";
    }

    if (password.newPassword.length < 8) {
        return "새 비밀번호는 8자 이상이어야 합니다.";
    }

    if (password.newPassword !== password.passwordConfirm) {
        return "새 비밀번호가 일치하지 않습니다.";
    }

    return "";
}


// 프로필 사진 검증
export function validateProfileImage(file) {

    const allowedTypes = [
        "image/jpeg",
        "image/png",
        "image/webp"
    ];

    if (!allowedTypes.includes(file.type)) {
        return "지원하지 않는 이미지 형식입니다.";
    }

    if (file.size > 5 * 1024 * 1024) {
        return "이미지는 최대 5MB까지 등록할 수 있습니다.";
    }

    return "";
}