package com.jpoparchive.back.member.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

// 회원 정보
@Entity
@Table(name = "members")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Member {

    // 회원 식별자
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 이메일
    @Column(nullable = false, unique = true, length = 255)
    private String email;

    // 닉네임
    @Column(nullable = false, unique = true, length = 20)
    private String nickname;

    // 비밀번호 해시
    @Column(nullable = false, length = 255)
    private String passwordHash;

    // 프로필 이미지
    @Column(length = 2048)
    private String profileImageUrl;

    // 회원 권한
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MemberRole role;

    // 회원 이용 상태
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MemberStatus status;

    // 이메일 인증 여부
    @Column(nullable = false)
    private boolean emailVerified;

    // 가입 일시
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // 회원 생성
    public Member(
            String email,
            String nickname,
            String passwordHash
    ) {
        this.email = email;
        this.nickname = nickname;
        this.passwordHash = passwordHash;
        this.role = MemberRole.USER;
        this.status = MemberStatus.ACTIVE;
        this.emailVerified = false;
    }

    // 가입 일시는 최초 저장 기준
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    // 이메일 인증 완료
    public void verifyEmail() {
        this.emailVerified = true;
    }

    // 닉네임 변경
    public void changeNickname(String nickname) {
        this.nickname = nickname;
    }
    // 비밀번호 변경
    public void changePassword(String passwordHash) {
        this.passwordHash = passwordHash;
    }
    // 프로필 사진 변경
    public void changeProfileImage(String imageUrl) {
        this.profileImageUrl = imageUrl;
    }

    public void changeStatus(MemberStatus status) {
        this.status = status;
    }
}
