// 이메일 형식 검증
export function isValidEmail(email) {

    const normalizedEmail = email.trim();

    return normalizedEmail.length <= 255 &&
        /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(normalizedEmail);
}


// 비밀번호 바이트 길이 검증
function isValidPasswordLength(password) {

    return new TextEncoder().encode(password).length <= 72;
}


// 로그인 입력값 검증
export function validateLogin(form) {

    const errors = {};

    if (!isValidEmail(form.email)) {
        errors.email = "올바른 이메일 주소를 입력해주세요.";
    }

    if (!form.password) {
        errors.password = "비밀번호를 입력해주세요.";
    }

    return errors;
}


// 회원가입 입력값 검증
export function validateSignup(form) {

    const errors = {};

    if (!isValidEmail(form.email)) {
        errors.email = "올바른 이메일 주소를 입력해주세요.";
    }

    if (form.nickname.trim().length < 2 ||
        form.nickname.trim().length > 20) {

        errors.nickname = "닉네임은 2~20자로 입력해주세요.";
    }

    if (form.password.length < 8) {

        errors.password = "비밀번호는 8자 이상이어야 합니다.";

    } else if (!isValidPasswordLength(form.password)) {

        errors.password = "비밀번호는 72바이트 이하여야 합니다.";
    }

    if (!form.passwordConfirm ||
        form.password !== form.passwordConfirm) {

        errors.passwordConfirm = "비밀번호를 확인해주세요.";
    }

    return errors;
}