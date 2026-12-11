package com.jpoparchive.back.member.repository;
import com.jpoparchive.back.member.entity.EmailVerificationToken;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface EmailVerificationTokenRepository extends JpaRepository<EmailVerificationToken,Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from EmailVerificationToken t where t.tokenHash = :hash")
    Optional<EmailVerificationToken> lockByHash(@Param("hash") String hash);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from EmailVerificationToken t where t.user.email = :email")
    Optional<EmailVerificationToken> lockByEmail(@Param("email") String email);
}
