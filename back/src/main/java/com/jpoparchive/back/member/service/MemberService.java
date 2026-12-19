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
import com.jpoparchive.back.member.dto.UpdateMemberRequest;
import org.springframework.dao.DataIntegrityViolationException;
import com.jpoparchive.back.member.dto.ChangePasswordRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.nio.charset.StandardCharsets;
import com.jpoparchive.back.member.dto.DeleteMemberRequest;
import com.jpoparchive.back.member.repository.EmailVerificationTokenRepository;
import com.jpoparchive.back.member.repository.FavoriteRepository;
import com.jpoparchive.back.review.repository.ReviewRepository;
import com.jpoparchive.back.review.service.ReviewPhotoService;

// 회원 정보 관리
@Service
@RequiredArgsConstructor
public class MemberService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailVerificationTokenRepository tokenRepository;
    private final ProfileImageService profileImageService;
    private final FavoriteRepository favoriteRepository;
    private final ReviewRepository reviewRepository;
    private final ReviewPhotoService reviewPhotoService;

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
    // 닉네임 변경
    @Transactional
    public MemberResponse updateMe(
            MemberPrincipal principal,
            UpdateMemberRequest request
    ) {

        // 1. 로그인 여부 확인
        if (principal == null) {
            throw new BusinessException(
                    ErrorCode.UNAUTHORIZED
            );
        }

        // 2. 현재 로그인한 회원 조회
        Member member = memberRepository
                .findOneById(principal.id())
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.UNAUTHORIZED
                ));

        // 3. 이용 정지 여부 확인
        if (member.getStatus() == MemberStatus.SUSPENDED) {
            throw new BusinessException(
                    ErrorCode.ACCOUNT_SUSPENDED
            );
        }

        // 4. 이메일 인증 여부 확인
        if (!member.isEmailVerified()) {
            throw new BusinessException(
                    ErrorCode.EMAIL_NOT_VERIFIED
            );
        }

        // 5. 새로운 닉네임 가져오기
        String nickname = request.nickname().trim();

        // 6. 닉네임 길이 재검증
        if (nickname.length() < 2 || nickname.length() > 20) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }

        // 7. 기존 닉네임과 같으면 그대로 반환
        if (nickname.equals(member.getNickname())) {
            return MemberResponse.from(member);
        }

        // 8. 닉네임 중복 확인
        if (memberRepository.existsByNickname(nickname)) {
            throw new BusinessException(
                    ErrorCode.NICKNAME_DUPLICATED
            );
        }

        // 9. 닉네임 변경
        member.changeNickname(nickname);

        // 10. 데이터베이스 저장
        try {
            memberRepository.saveAndFlush(member);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(
                    ErrorCode.NICKNAME_DUPLICATED
            );
        }

        // 11. 변경된 회원 정보 반환
        return MemberResponse.from(member);
    }
    // 비밀번호 변경
    @Transactional
    public void changePassword(
            MemberPrincipal principal,
            ChangePasswordRequest request
    ) {

        // 1. 로그인 여부 확인
        if (principal == null) {
            throw new BusinessException(
                    ErrorCode.UNAUTHORIZED
            );
        }

        // 2. 현재 로그인한 회원 조회
        Member member = memberRepository
                .findOneById(principal.id())
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.UNAUTHORIZED
                ));

        // 3. 이용 정지 여부 확인
        if (member.getStatus() == MemberStatus.SUSPENDED) {
            throw new BusinessException(
                    ErrorCode.ACCOUNT_SUSPENDED
            );
        }

        // 4. 이메일 인증 여부 확인
        if (!member.isEmailVerified()) {
            throw new BusinessException(
                    ErrorCode.EMAIL_NOT_VERIFIED
            );
        }

        // 5. 현재 비밀번호와 새 비밀번호 가져오기
        String currentPassword = request.currentPassword();
        String newPassword = request.newPassword();

        // 6. 비밀번호 길이 검증
        if (currentPassword.getBytes(StandardCharsets.UTF_8).length > 72
                || newPassword.length() < 8
                || newPassword.getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }

        // 7. 현재 비밀번호가 일치하는지 확인
        if (!passwordEncoder.matches(
                currentPassword,
                member.getPasswordHash()
        )) {
            throw new BusinessException(
                    ErrorCode.INVALID_CREDENTIALS
            );
        }

        // 8. 새 비밀번호 해시 처리
        String newPasswordHash =
                passwordEncoder.encode(newPassword);

        // 9. 회원 비밀번호 변경
        member.changePassword(newPasswordHash);

        // 10. 데이터베이스 저장
        memberRepository.save(member);
    }
    // 회원 탈퇴
    @Transactional
    public void deleteMe(
            MemberPrincipal principal,
            DeleteMemberRequest request
    ) {

        // 1. 로그인 여부 확인
        if (principal == null) {
            throw new BusinessException(
                    ErrorCode.UNAUTHORIZED
            );
        }

        // 2. 현재 로그인한 회원 조회
        Member member = memberRepository
                .findOneById(principal.id())
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.UNAUTHORIZED
                ));

        // 3. 이용 정지 여부 확인
        if (member.getStatus() == MemberStatus.SUSPENDED) {
            throw new BusinessException(
                    ErrorCode.ACCOUNT_SUSPENDED
            );
        }

        // 4. 이메일 인증 여부 확인
        if (!member.isEmailVerified()) {
            throw new BusinessException(
                    ErrorCode.EMAIL_NOT_VERIFIED
            );
        }

        // 5. 현재 비밀번호 가져오기
        String currentPassword = request.currentPassword();

        // BCrypt 입력 길이 검사
        if (currentPassword
                .getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }

        // 6. 현재 비밀번호 일치 여부 확인
        if (!passwordEncoder.matches(
                currentPassword,
                member.getPasswordHash()
        )) {
            throw new BusinessException(
                    ErrorCode.INVALID_CREDENTIALS
            );
        }

        // 7. 해당 회원의 이메일 인증 데이터 삭제
        tokenRepository.deleteAllByMemberId(member.getId());

        // 7-1. 회원 삭제 성공 후 프로필 사진 삭제
        profileImageService.deleteAfterCommit(
                member.getProfileImageUrl()
        );

        // 회원의 즐겨찾기 전체 삭제
        favoriteRepository.deleteAllByMemberId(member.getId());

        reviewPhotoService.deleteAllByMemberAfterCommit(member.getId());
        // 회원이 작성한 후기 전체 삭제
        reviewRepository.deleteAll(
                reviewRepository.findAllByMember_Id(
                        member.getId())
        );

        reviewRepository.flush();

        // 8. 회원 정보 삭제
        memberRepository.delete(member);
    }
}