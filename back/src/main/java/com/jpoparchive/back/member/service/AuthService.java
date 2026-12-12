package com.jpoparchive.back.member.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.member.dto.SignupRequest;
import com.jpoparchive.back.member.entity.Member;
import com.jpoparchive.back.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

// 회원 인증 처리
@Service
@RequiredArgsConstructor
public class AuthService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate transactionTemplate;


    // 회원가입
    @Transactional(propagation = Propagation.NEVER)
    public Long signup(SignupRequest request) {

        String email = normalizeEmail(request.email());
        String nickname = request.nickname().trim();
        String password = request.password();

        // 입력값 검증
        validateSignupInput(nickname, password);

        // 중복 검증
        validateDuplicate(email, nickname);

        // 비밀번호 해시 처리
        String passwordHash = passwordEncoder.encode(password);

        try {

            // 회원 생성 및 저장
            return transactionTemplate.execute(status -> {

                Member member = new Member(
                        email,
                        nickname,
                        passwordHash
                );

                return memberRepository.save(member).getId();
            });

        } catch (DataIntegrityViolationException e) {

            // 동시 회원가입 요청에 의한 중복 검증
            validateDuplicate(email, nickname);

            throw e;
        }

    }


    // 회원가입 입력값 검증
    private void validateSignupInput(
            String nickname,
            String password
    ) {

        // 닉네임 길이 검증
        if (nickname.length() < 2 || nickname.length() > 20) {
            throw new BusinessException(ErrorCode.BAD_REQUEST);
        }

        // 비밀번호 길이 검증
        if (password.length() < 8
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BusinessException(ErrorCode.BAD_REQUEST);
        }
    }


    // 회원 정보 중복 검증
    private void validateDuplicate(
            String email,
            String nickname
    ) {

        if (memberRepository.existsByEmail(email)) {
            throw new BusinessException(
                    ErrorCode.EMAIL_DUPLICATED
            );
        }

        if (memberRepository.existsByNickname(nickname)) {
            throw new BusinessException(
                    ErrorCode.NICKNAME_DUPLICATED
            );
        }
    }


    // 이메일 정규화
    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}