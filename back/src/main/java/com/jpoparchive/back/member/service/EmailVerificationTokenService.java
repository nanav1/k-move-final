package com.jpoparchive.back.member.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.Locale;

// 이메일 인증번호 생성 및 검증
@Service
public class EmailVerificationTokenService {

    private final SecureRandom secureRandom = new SecureRandom();
    private final byte[] secretKey;

    public EmailVerificationTokenService(
            @Value("${app.auth.verification.secret}") String secret
    ) {

        this.secretKey = Base64.getDecoder().decode(secret);

        if (secretKey.length < 32) {
            throw new IllegalArgumentException(
                    "이메일 인증 비밀키는 32바이트 이상이어야 합니다."
            );
        }
    }


    // 6자리 인증번호 생성
    public String generateCode() {

        return String.format(
                Locale.ROOT,
                "%06d",
                secureRandom.nextInt(1_000_000)
        );
    }


    // 인증번호 해시 생성
    public String hashCode(Long memberId, String code) {

        byte[] salt = new byte[16];
        secureRandom.nextBytes(salt);

        byte[] hash = calculateHmac(memberId, code, salt);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(
                        ByteBuffer.allocate(48)
                                .put(salt)
                                .put(hash)
                                .array()
                );
    }


    // 인증번호 일치 여부 확인
    public boolean matches(
            Long memberId,
            String code,
            String storedHash
    ) {

        byte[] stored;

        try {
            stored = Base64.getUrlDecoder().decode(storedHash);

        } catch (IllegalArgumentException e) {
            return false;
        }

        if (stored.length != 48) {
            return false;
        }

        byte[] salt = Arrays.copyOfRange(stored, 0, 16);
        byte[] expected = Arrays.copyOfRange(stored, 16, 48);

        byte[] actual = calculateHmac(memberId, code, salt);

        return MessageDigest.isEqual(expected, actual);
    }


    // HMAC-SHA256 계산
    private byte[] calculateHmac(
            Long memberId,
            String code,
            byte[] salt
    ) {

        try {

            Mac mac = Mac.getInstance("HmacSHA256");

            mac.init(
                    new SecretKeySpec(secretKey, "HmacSHA256")
            );

            mac.update(salt);

            mac.update(
                    (memberId + ":" + code)
                            .getBytes(StandardCharsets.UTF_8)
            );

            return mac.doFinal();

        } catch (GeneralSecurityException e) {

            throw new IllegalStateException(
                    "인증번호 해시 생성에 실패했습니다.", e
            );
        }
    }
}