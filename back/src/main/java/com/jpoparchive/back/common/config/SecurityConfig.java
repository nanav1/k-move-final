package com.jpoparchive.back.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

// 보안 설정
@Configuration
public class SecurityConfig {

    // 인증 정보 세션 저장소
    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityContextRepository securityContextRepository,
            Environment environment
    ) throws Exception {

        // 세션 관리
        http.sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
        );

        // 인증 정보 관리
        http.securityContext(context -> context
                .securityContextRepository(securityContextRepository)
                .requireExplicitSave(true)
        );

        // 접근 권한
        http.authorizeHttpRequests(auth -> {

            auth.requestMatchers("/api/health").permitAll();

            // 관리자 전용 API
            auth.requestMatchers("/api/admin/**").hasRole("ADMIN");

            // 개발 모드 (개발 종료 후 제거)
            configureDevAuthorization(auth, environment);
            // ------------------------------------------------

            auth.anyRequest().authenticated();
        });

        // 로그아웃 설정
        http.logout(logout -> logout
                .logoutUrl("/api/auth/logout")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .deleteCookies("JSESSIONID")
                .logoutSuccessHandler((request, response, authentication) ->
                        response.setStatus(204))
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

    // ---------------------------------------------------------------------------------------
}