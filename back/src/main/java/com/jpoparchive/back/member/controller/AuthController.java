package com.jpoparchive.back.member.controller;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.common.response.ApiResponse;
import com.jpoparchive.back.member.dto.LoginRequest;
import com.jpoparchive.back.member.dto.SignupRequest;
import com.jpoparchive.back.member.entity.User;
import com.jpoparchive.back.member.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Profile("auth-local")
@RestController
@RequiredArgsConstructor
public class AuthController {

    private static final String PROOF = "AUTH_SIGNUP_BROWSER_PROOF";
    private final AuthService auth;
    private final SecurityContextRepository contexts;
    private final CsrfTokenRepository csrfRepository;
    private final Cache<String, AtomicInteger> signupLimits = Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofHours(1)).maximumSize(10_000).build();
    private final Cache<String, AtomicInteger> loginLimits = Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofMinutes(15)).maximumSize(10_000).build();

    @GetMapping(value = "/auth-test.html", produces = "text/html;charset=UTF-8")
    public Resource demoPage() {
        return new ClassPathResource("auth-demo/auth-test.html");
    }

    @GetMapping("/api/auth/csrf")
    public ResponseEntity<ApiResponse<CsrfResponse>> csrf(CsrfToken token) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(ApiResponse.success(new CsrfResponse(token.getHeaderName(), token.getToken())));
    }

    @PostMapping("/api/auth/signup")
    public ResponseEntity<ApiResponse<Map<String, String>>> signup(
            @Valid @RequestBody SignupRequest request, HttpServletRequest http
    ) {
        limit(signupLimits, "signup:" + http.getRemoteAddr(), 10);
        HttpSession session = http.getSession(true);
        String proof = (String) session.getAttribute(PROOF);
        if (proof == null) {
            proof = AuthService.randomToken();
            session.setAttribute(PROOF, proof);
        }
        auth.signup(request, proof);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                true, "인증 메일을 발송했습니다.", Map.of("status", "PENDING_VERIFICATION")));
    }

    @PostMapping("/api/auth/verify-email")
    public ApiResponse<MemberResponse> verify(
            @Valid @RequestBody VerifyRequest request, HttpServletRequest http, HttpServletResponse response
    ) {
        User user = auth.verify(request.token(), proof(http));
        authenticate(user, http, response);
        return ApiResponse.success(MemberResponse.from(user));
    }

    @PostMapping("/api/auth/resend-verification")
    public ApiResponse<Void> resend(@Valid @RequestBody ResendRequest request, HttpServletRequest http) {
        limit(signupLimits, "resend:" + http.getRemoteAddr(), 10);
        String browserProof = proof(http);
        if (browserProof == null) {
            browserProof = AuthService.randomToken();
        }
        auth.resend(request.email(), request.password(), browserProof);
        http.getSession(true).setAttribute(PROOF, browserProof);
        return new ApiResponse<>(true, "새 인증 메일을 발송했습니다.", null);
    }

    @PostMapping("/api/auth/login")
    public ApiResponse<MemberResponse> login(
            @Valid @RequestBody LoginRequest request, HttpServletRequest http, HttpServletResponse response
    ) {
        limit(loginLimits, "login:" + http.getRemoteAddr(), 30);
        User user = auth.login(request);
        authenticate(user, http, response);
        return ApiResponse.success(MemberResponse.from(user));
    }

    @GetMapping("/api/users/me")
    public ApiResponse<MemberResponse> me(Authentication principal) {
        return ApiResponse.success(MemberResponse.from(auth.me(principal.getName())));
    }

    private void limit(Cache<String, AtomicInteger> cache, String key, int max) {
        if (cache.get(key, ignored -> new AtomicInteger()).incrementAndGet() > max) {
            throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS, "요청 횟수를 초과했습니다. 잠시 후 다시 시도해 주세요.");
        }
    }

    private String proof(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session == null ? null : (String) session.getAttribute(PROOF);
    }

    private void authenticate(User user, HttpServletRequest request, HttpServletResponse response) {
        request.getSession(true);
        request.changeSessionId();
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                user.getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole())));
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        contexts.saveContext(context, request, response);
        csrfRepository.saveToken(null, request, response);
    }

    public record VerifyRequest(@NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{43}") String token) {}
    public record ResendRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @Size(max = 72) String password
    ) {}
    public record CsrfResponse(String headerName, String token) {}

    public record MemberResponse(Long id, String nickname, String email, boolean emailVerified, String role) {
        static MemberResponse from(User user) {
            return new MemberResponse(user.getId(), user.getNickname(), user.getEmail(), user.isEmailVerified(), user.getRole());
        }
    }
}
