package com.jpoparchive.back.member.entity;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;

@Entity @Table(name="auth_demo_users") @Getter
public class User {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @Column(name="username", nullable=false, unique=true, length=30)
    private String nickname;
    @Column(nullable=false, unique=true, length=254)
    private String email;
    @Column(nullable=false, length=100)
    private String passwordHash;
    @Column(nullable=false)
    private boolean emailVerified;
    @Column(nullable=false, length=20)
    private String role = "USER";
    @Column(nullable=false)
    private Instant createdAt = Instant.now();
    protected User() {}
    public User(String nickname, String email, String passwordHash) {
        this.nickname=nickname; this.email=email; this.passwordHash=passwordHash;
    }
    public void verifyEmail() { this.emailVerified=true; }
}
