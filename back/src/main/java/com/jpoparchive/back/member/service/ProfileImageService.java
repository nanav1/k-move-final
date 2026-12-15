package com.jpoparchive.back.member.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.external.storage.ProfileImageStorage;
import com.jpoparchive.back.member.entity.Member;
import com.jpoparchive.back.member.entity.MemberStatus;
import com.jpoparchive.back.member.repository.MemberRepository;
import com.jpoparchive.back.member.security.MemberPrincipal;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HexFormat;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProfileImageService {

    private final MemberRepository memberRepository;
    private final ProfileImageStorage storage;

    private static final String PREFIX =
            "/api/users/profile-images/";

    private static final long MAX_SIZE =
            5 * 1024 * 1024;

    // 프로필 사진 등록 및 변경
    @Transactional
    public void update(
            MemberPrincipal principal,
            MultipartFile file
    ) {

        Member member = requireMember(principal);

        // 1. 파일 용량 검사
        if (file == null || file.isEmpty()
                || file.getSize() > MAX_SIZE) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST);
        }

        // 2. 파일 데이터 가져오기
        byte[] bytes;

        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST);
        }

        // 3. 이미지 형식 검사
        String extension = detectExtension(bytes);

        // 4. 고유한 파일 이름 생성
        String key = UUID.randomUUID()
                + "." + extension;

        String oldUrl = member.getProfileImageUrl();

        // 5. 저장소에 새 사진 저장
        storage.put(key, bytes, contentType(key));

        // DB 저장 실패 시 새 사진 제거
        TransactionSynchronizationManager
                .registerSynchronization(
                        new TransactionSynchronization() {
                            @Override
                            public void afterCompletion(int status) {
                                if (status == STATUS_ROLLED_BACK) {
                                    deleteQuietly(key);
                                }
                            }
                        });

        // 6. DB에 새 사진 주소 저장
        member.changeProfileImage(PREFIX + key);

        // 7. DB 저장 성공 후 이전 사진 삭제
        deleteAfterCommit(oldUrl);
    }

    // 프로필 사진 삭제
    @Transactional
    public void delete(MemberPrincipal principal) {

        Member member = requireMember(principal);

        String oldUrl = member.getProfileImageUrl();

        // DB에서 사진 주소 제거
        member.changeProfileImage(null);

        // DB 처리 성공 후 실제 사진 삭제
        deleteAfterCommit(oldUrl);
    }

    // 사진 조회
    public byte[] get(String key) {

        if (!validKey(key)
                || !memberRepository
                .existsByProfileImageUrl(PREFIX + key)) {

            throw new BusinessException(
                    ErrorCode.NOT_FOUND);
        }

        return storage.get(key);
    }

    // 로그인 회원 확인
    private Member requireMember(
            MemberPrincipal principal
    ) {

        if (principal == null) {
            throw new BusinessException(
                    ErrorCode.UNAUTHORIZED);
        }

        Member member = memberRepository
                .findOneById(principal.id())
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.UNAUTHORIZED));

        if (member.getStatus() == MemberStatus.SUSPENDED) {
            throw new BusinessException(
                    ErrorCode.ACCOUNT_SUSPENDED);
        }

        if (!member.isEmailVerified()) {
            throw new BusinessException(
                    ErrorCode.EMAIL_NOT_VERIFIED);
        }

        return member;
    }

    // 파일 헤더를 이용한 이미지 형식 검사
    private String detectExtension(byte[] bytes) {

        if (bytes.length < 12) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST);
        }

        String header = HexFormat.of()
                .formatHex(bytes, 0, 12);

        // JPEG
        if (header.startsWith("ffd8ff")) {
            return "jpg";
        }

        // PNG
        if (header.startsWith("89504e470d0a1a0a")) {
            return "png";
        }

        // WebP
        if (header.startsWith("52494646")
                && header.substring(16)
                .equals("57454250")) {
            return "webp";
        }

        throw new BusinessException(
                ErrorCode.BAD_REQUEST);
    }

    // 이미지 응답 형식
    public String contentType(String key) {

        if (key.endsWith(".jpg")) {
            return "image/jpeg";
        }

        if (key.endsWith(".png")) {
            return "image/png";
        }

        if (key.endsWith(".webp")) {
            return "image/webp";
        }

        throw new BusinessException(
                ErrorCode.BAD_REQUEST);
    }

    // 안전한 파일 이름인지 확인
    private boolean validKey(String key) {
        return key != null && key.matches(
                "[0-9a-f-]{36}\\.(jpg|png|webp)");
    }

    // DB 변경 성공 후 기존 파일 삭제
    public void deleteAfterCommit(String url) {

        if (url == null || !url.startsWith(PREFIX)) {
            return;
        }

        String key = url.substring(PREFIX.length());

        if (!validKey(key)) {
            return;
        }

        TransactionSynchronizationManager
                .registerSynchronization(
                        new TransactionSynchronization() {
                            @Override
                            public void afterCommit() {
                                deleteQuietly(key);
                            }
                        });
    }

    private void deleteQuietly(String key) {

        try {
            storage.delete(key);
        } catch (RuntimeException e) {
            log.warn("프로필 사진 삭제 실패: {}", key, e);
        }
    }
}