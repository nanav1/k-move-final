package com.jpoparchive.back.member.service;

import org.springframework.context.annotation.Profile;
import com.jpoparchive.back.member.dto.*;
import com.jpoparchive.back.member.entity.*;
import com.jpoparchive.back.member.repository.*;
import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;

@Profile("auth-local")
@Service @RequiredArgsConstructor
public class AuthService {
    private final UserRepository users;
    private final EmailVerificationTokenRepository tokens;
    private final PasswordEncoder passwords;
    private final EmailService emailService;
    private static final SecureRandom RANDOM=new SecureRandom();
    public static String randomToken() {
        byte[] bytes=new byte[32]; RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
    private static String hash(String value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    private static String normalize(String s) { return s.strip().toLowerCase(Locale.ROOT); }
    private static BusinessException error(ErrorCode status,String message) { return new BusinessException(status,message); }
    private static boolean sameBrowser(EmailVerificationToken token, String proof) {
        return proof != null && MessageDigest.isEqual(
                token.getBrowserProofHash().getBytes(StandardCharsets.UTF_8),
                hash(proof).getBytes(StandardCharsets.UTF_8));
    }

    private static void checkPasswordLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw error(ErrorCode.BAD_REQUEST, "비밀번호는 UTF-8 기준 72바이트 이하여야 합니다.");
        }
    }

    @Transactional
    public void signup(SignupRequest request,String proof) {
        checkPasswordLength(request.getPassword());
        String nickname=request.getNickname(); String email=normalize(request.getEmail());
        if(users.existsByNickname(nickname)) throw error(ErrorCode.CONFLICT,"이미 사용 중인 닉네임입니다.");
        if(users.existsByEmail(email)) throw error(ErrorCode.CONFLICT,"이미 등록된 이메일입니다.");
        User user=users.saveAndFlush(new User(nickname,email,passwords.encode(request.getPassword())));
        EmailVerificationToken token=new EmailVerificationToken(user,hash(proof));
        String raw=randomToken(); token.issue(hash(raw),Instant.now()); tokens.saveAndFlush(token);
        // 발송 실패 시 현재 트랜잭션을 롤백한다. 운영에서는 outbox/재시도 정책을 별도 설계한다.
        emailService.sendVerificationEmail(email,raw);
    }
    @Transactional
    public User verify(String raw,String proof) {
        EmailVerificationToken token=tokens.lockByHash(hash(raw)).orElseThrow(()->error(ErrorCode.BAD_REQUEST,"유효하지 않은 인증 링크입니다."));
        if(token.getUsedAt()!=null || token.getUser().isEmailVerified()) throw error(ErrorCode.CONFLICT,"이미 인증된 계정입니다. 로그인해 주세요.");
        if (!sameBrowser(token, proof)) {
            throw error(ErrorCode.FORBIDDEN, "?? ?? ???? ??? ?????? ??? ???.");
        }
        Instant now=Instant.now();
        if(!token.getExpiresAt().isAfter(now)) throw error(ErrorCode.BAD_REQUEST,"인증 링크가 만료되었습니다. 재발송해 주세요.");
        token.consume(now); token.getUser().verifyEmail();
        return token.getUser();
    }
    @Transactional
    public void resend(String email, String password, String proof) {
        EmailVerificationToken token = tokens.lockByEmail(normalize(email)).orElseThrow(() ->
                error(ErrorCode.BAD_REQUEST, "?? ?? ?? ??? ??? ???."));
        if (token.getUser().isEmailVerified()) {
            throw error(ErrorCode.CONFLICT, "?? ??? ?????.");
        }
        if (!sameBrowser(token, proof)) {
            if (password == null || password.isBlank()) {
                throw error(ErrorCode.FORBIDDEN, "??? ???? ????? ??? ?? ??? ?? ??? ???.");
            }
            checkPasswordLength(password);
            if (!passwords.matches(password, token.getUser().getPasswordHash())) {
                throw error(ErrorCode.UNAUTHORIZED, "??? ?? ????? ???? ????.");
            }
        }

        Instant now = Instant.now();
        if (now.isBefore(token.getSentAt().plusSeconds(60))) {
            throw error(ErrorCode.TOO_MANY_REQUESTS, "??? ?? ? 60?? ??? ?? ??? ? ????.");
        }
        if (token.getSendCount() >= 5) {
            if (now.isBefore(token.getSentAt().plus(Duration.ofDays(1)))) {
                throw error(ErrorCode.TOO_MANY_REQUESTS, "?? ??? ??????. ??? ?? 24?? ? ?? ??? ???.");
            }
            token.resetSendCount();
        }

        String raw = randomToken();
        token.bindToBrowser(hash(proof));
        token.issue(hash(raw), now);
        tokens.flush();
        emailService.sendVerificationEmail(token.getUser().getEmail(), raw);
    }

    @Transactional(readOnly=true)
    public User login(LoginRequest request) {
        checkPasswordLength(request.password());
        User user=users.findByEmail(normalize(request.email())).orElse(null);
        // 존재하지 않는 이메일도 BCrypt 비교 수행 (응답 시간 차이 완화).
        String stored=user==null?"$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy":user.getPasswordHash();
        if(!passwords.matches(request.password(),stored) || user==null) throw error(ErrorCode.UNAUTHORIZED,"이메일 또는 비밀번호가 올바르지 않습니다.");
        if(!user.isEmailVerified()) throw error(ErrorCode.FORBIDDEN,"이메일 인증이 필요합니다.");
        return user;
    }
    @Transactional(readOnly=true)
    public User me(String email) {
        return users.findByEmail(email).filter(User::isEmailVerified).orElseThrow(()->error(ErrorCode.UNAUTHORIZED,"로그인이 필요합니다."));
    }
}
