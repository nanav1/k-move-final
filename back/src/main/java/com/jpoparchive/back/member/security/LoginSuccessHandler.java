package com.jpoparchive.back.member.security;

import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.common.response.ApiResponse;
import com.jpoparchive.back.member.dto.MemberResponse;
import com.jpoparchive.back.member.entity.Member;
import com.jpoparchive.back.member.repository.MemberRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

// 로그인 성공 처리
@Component
@RequiredArgsConstructor
public class LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final MemberRepository memberRepository;
    private final JsonMapper jsonMapper;
    private final SecurityContextRepository securityContextRepository;


    // 로그인 성공 응답
    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException {

        // 로그인 회원 식별 정보 조회
        MemberPrincipal principal =
                (MemberPrincipal) authentication.getPrincipal();

        // 회원 정보 조회
        Member member;

        try {
            member = memberRepository.findById(principal.id())
                    .orElse(null);

        } catch (DataAccessException e) {
            handleResponseFailure(
                    request, response, authentication,
                    ErrorCode.INTERNAL_SERVER_ERROR
            );
            return;
        }

        // 회원 정보가 존재하지 않는 경우
        if (member == null) {
            handleResponseFailure(
                    request, response, authentication,
                    ErrorCode.UNAUTHORIZED
            );
            return;
        }

        // 응답 DTO 변환
        MemberResponse memberResponse = MemberResponse.from(member);

        // JSON 응답 설정
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        // 공통 응답 반환
        response.getWriter().write(
                jsonMapper.writeValueAsString(
                        ApiResponse.success(memberResponse)
                )
        );
    }


    // 회원 정보 조회 실패 시 인증 상태 제거
    private void handleResponseFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication,
            ErrorCode errorCode
    ) throws IOException {

        SecurityContextLogoutHandler logoutHandler =
                new SecurityContextLogoutHandler();

        logoutHandler.setSecurityContextRepository(
                securityContextRepository
        );
        logoutHandler.logout(request, response, authentication);

        response.setStatus(errorCode.getStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(
                jsonMapper.writeValueAsString(
                        ApiResponse.fail(
                                errorCode.name(),
                                errorCode.getMessage()
                        )
                )
        );
    }
}