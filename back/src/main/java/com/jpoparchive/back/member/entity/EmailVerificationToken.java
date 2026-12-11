package com.jpoparchive.back.member.entity;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;

@Entity @Table(name="auth_demo_email_tokens") @Getter
public class EmailVerificationToken {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @OneToOne(optional=false, fetch=FetchType.LAZY)
    @JoinColumn(name="user_id", nullable=false, unique=true)
    private User user;
    @Column(nullable=false, unique=true, length=64)
    private String tokenHash;
    @Column(nullable=false, length=64)
    private String browserProofHash;
    @Column(nullable=false) private Instant expiresAt;
    @Column(nullable=false) private Instant sentAt;
    @Column(nullable=false) private int sendCount;
    private Instant usedAt;
    protected EmailVerificationToken() {}
    public EmailVerificationToken(User user, String proofHash) {
        this.user=user; this.browserProofHash=proofHash;
    }
    public void issue(String hash, Instant now) {
        this.tokenHash=hash; this.sentAt=now; this.expiresAt=now.plusSeconds(1800);
        this.sendCount++; this.usedAt=null;
    }
    public void bindToBrowser(String proofHash) {
        this.browserProofHash = proofHash;
    }

    public void resetSendCount() {
        this.sendCount = 0;
    }

    public void consume(Instant now) { this.usedAt=now; }
}
