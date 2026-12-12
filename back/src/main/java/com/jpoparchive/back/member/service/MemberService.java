package com.jpoparchive.back.member.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.member.dto.MemberResponse;
import com.jpoparchive.back.member.entity.Member;
import com.jpoparchive.back.member.entity.MemberStatus;
import com.jpoparchive.back.member.repository.MemberRepository;
import com.jpoparchive.back.member.security.MemberPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 회원 정보 관리
@Service
@RequiredArgsConstructor
public class MemberService {

    private final MemberRepository memberRepository;


    // 현재 로그인 회원 정보 조회
    @Transactional(readOnly = true)
    public MemberResponse getMe(MemberPrincipal principal) {

        // 로그인 여부 확인
        if (principal == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        // 회원 조회
        Member member = memberRepository.findById(principal.id())
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.UNAUTHORIZED
                ));

        // 이용 정지 여부 확인
        if (member.getStatus() == MemberStatus.SUSPENDED) {
            throw new BusinessException(
                    ErrorCode.ACCOUNT_SUSPENDED
            );
        }

        // 이메일 인증 여부 확인
        if (!member.isEmailVerified()) {
            throw new BusinessException(
                    ErrorCode.EMAIL_NOT_VERIFIED
            );
        }

        // 회원 정보 반환
        return MemberResponse.from(member);
    }
}