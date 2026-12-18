package com.jpoparchive.back.common.config;

import com.jpoparchive.back.member.security.MemberAuthenticationProvider;
import com.jpoparchive.back.member.security.LoginSuccessHandler;
import com.jpoparchive.back.member.security.LoginFailureHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import com.jpoparchive.back.common.security.SecurityExceptionHandler;
import com.jpoparchive.back.member.repository.MemberRepository;
import com.jpoparchive.back.member.security.MemberStatusFilter;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import com.jpoparchive.back.member.security.AuthRateLimitFilter;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

// 보안 설정
@Configuration
public class SecurityConfig {

    // 비밀번호 해시 처리
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // 인증 정보 세션 저장소
    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityContextRepository securityContextRepository,
            Environment environment,
            MemberAuthenticationProvider memberAuthenticationProvider,
            LoginSuccessHandler loginSuccessHandler,
            LoginFailureHandler loginFailureHandler,
            SecurityExceptionHandler securityExceptionHandler,
            MemberRepository memberRepository
    ) throws Exception {

        // 세션 관리
        http.sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                .sessionFixation(fixation -> fixation.changeSessionId())
        );

        // 인증 정보 관리
        http.securityContext(context -> context
                .securityContextRepository(securityContextRepository)
                .requireExplicitSave(true)
        );

        // 회원 인증 처리
        http.authenticationProvider(memberAuthenticationProvider);

        // 이전 요청 자동 저장 비활성화
        http.requestCache(cache -> cache.disable());

        // 접근 권한
        http.authorizeHttpRequests(auth -> {

            // 비회원 접근 허용

            auth.requestMatchers(
                    HttpMethod.GET,
                    "/api/users/profile-images/*",
                    "/api/concerts",
                    "/api/concerts/{concertId:[0-9]+}",
                    "/api/home/summary"
            ).permitAll();

            // 비회원도 공개 후기 조회 가능
            auth.requestMatchers(
                    HttpMethod.GET,
                    "/api/reviews/{reviewId:[0-9]+}"
            ).permitAll();

            // 비회원의 공개 커뮤니티 데이터 조회 허용
            auth.requestMatchers(
                    HttpMethod.GET,
                    "/api/reviews/public",
                    "/api/reviews/{reviewId:[0-9]+}/comments",
                    "/api/reviews/{reviewId:[0-9]+}/likes"
            ).permitAll();

            // 공연·앨범·곡의 공개 관련 기록 조회 허용
            auth.requestMatchers(
                    HttpMethod.GET,
                    "/api/concerts/*/reviews",
                    "/api/albums/*/reviews",
                    "/api/songs/*/reviews"
            ).permitAll();

            // 후기 이미지 조회 허용
            auth.requestMatchers(
                    HttpMethod.GET,
                    "/api/images/reviews/*/*"
            ).permitAll();

            auth.requestMatchers("/api/health").permitAll();

            auth.requestMatchers(
                    HttpMethod.GET,
                    "/api/auth/csrf",
                    "/api/auth/verification-status",
                    "/api/search",
                    "/api/detail",
                    "/api/music/image",
                    "/api/artists/*",
                    "/api/artists/*/albums",
                    "/api/artists/*/albums/recent",
                    "/api/artists/*/concerts",
                    "/api/concerts/external/*",
                    "/api/concerts/{concertId:[0-9]+}",
                    "/api/concerts/songs/resolve",
                    "/api/concerts/{concertId:[0-9]+}/sessions/{sessionId:[0-9]+}/setlist"
            ).permitAll();

            auth.requestMatchers(
                    HttpMethod.POST,
                    "/api/auth/signup",
                    "/api/auth/verify-email",
                    "/api/auth/resend-verification",
                    "/api/auth/login",
                    "/api/auth/logout"
            ).permitAll();

            // 관리자 전용 API
            auth.requestMatchers("/api/admin/**").hasRole("ADMIN");

            // 개발 모드 (개발 종료 후 제거)
            configureDevAuthorization(auth, environment);
            // ------------------------------------------------

            auth.anyRequest().authenticated();
        });

        // 로그인 설정
        http.formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/api/auth/login")
                .usernameParameter("email")
                .passwordParameter("password")
                .securityContextRepository(securityContextRepository)
                .successHandler(loginSuccessHandler)
                .failureHandler(loginFailureHandler)
        );

        // 로그아웃 설정
        http.logout(logout -> logout
                .logoutUrl("/api/auth/logout")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .deleteCookies("JSESSIONID")
                .logoutSuccessHandler((request, response, authentication) ->
                        response.setStatus(204))
        );

        // 인증 및 접근 권한 오류 처리
        http.exceptionHandling(exception -> exception
                .authenticationEntryPoint(securityExceptionHandler)
                .accessDeniedHandler(securityExceptionHandler)
        );

        // 로그인 회원의 이용 상태 검증
        http.addFilterBefore(
                new MemberStatusFilter(
                        memberRepository,
                        securityContextRepository,
                        securityExceptionHandler
                ),
                AuthorizationFilter.class
        );

        // 회원 인증 요청 횟수 제한
        http.addFilterBefore(
                new AuthRateLimitFilter(securityExceptionHandler),
                UsernamePasswordAuthenticationFilter.class
        );


        return http.build();
    }















    // ------------------------------------------------------------
    // 개발 모드 (개발 종료 후 제거)
    // ------------------------------------------------------------

    // 개발용 인증 접근 권한 설정
    private void configureDevAuthorization(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>
                    .AuthorizationManagerRequestMatcherRegistry auth,
            Environment environment
    ) {

        boolean devMode = environment.getProperty(
                "app.dev-auth.enabled",
                Boolean.class,
                false
        ) && environment.acceptsProfiles(
                Profiles.of("dev & !prod")
        );

        if (devMode) {
            auth.requestMatchers("/api/dev/**")
                    .access((authentication, context) ->
                            new AuthorizationDecision(
                                    isLocalAddress(
                                            context.getRequest().getRemoteAddr()
                                    )
                            )
                    );
        } else {
            auth.requestMatchers("/api/dev/**").denyAll();
        }
    }

    // 로컬 주소 확인
    private boolean isLocalAddress(String address) {
        return "127.0.0.1".equals(address)
                || "::1".equals(address)
                || "0:0:0:0:0:0:0:1".equals(address);
    }

    // ------------------------------------------------------------
}