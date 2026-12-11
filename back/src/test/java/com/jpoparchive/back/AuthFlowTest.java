package com.jpoparchive.back;
import com.jpoparchive.back.member.dto.*;
import com.jpoparchive.back.member.service.*;
import com.jpoparchive.back.member.repository.UserRepository;
import com.jpoparchive.back.common.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import java.sql.Timestamp;
import java.time.Instant;
import com.jpoparchive.back.common.exception.ErrorCode;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:authflow;DB_CLOSE_DELAY=-1", "spring.jpa.hibernate.ddl-auto=create-drop"})
@ActiveProfiles("auth-local")
class AuthFlowTest {
    @Autowired AuthService auth;
    @Autowired UserRepository users;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean EmailService mail;
    @Test void signupVerifyLogin() {
        var request=new SignupRequest();
        request.setNickname("music123");request.setEmail("flow@example.com");request.setPassword("jpop1234!");
        String proof=AuthService.randomToken();
        auth.signup(request,proof);
        var saved=users.findByEmail(request.getEmail()).orElseThrow();
        assertFalse(saved.isEmailVerified());
        assertNotEquals(request.getPassword(),saved.getPasswordHash());
        assertThrows(BusinessException.class,()->auth.login(new LoginRequest(request.getEmail(),request.getPassword())));
        assertThrows(BusinessException.class,()->auth.signup(request,proof));
        var captured=ArgumentCaptor.forClass(String.class);
        verify(mail).sendVerificationEmail(eq(request.getEmail()),captured.capture());
        String token=captured.getValue();
        assertThrows(BusinessException.class,()->auth.verify(token,AuthService.randomToken()));
        assertTrue(auth.verify(token,proof).isEmailVerified());
        assertThrows(BusinessException.class,()->auth.verify(token,proof));
        assertTrue(auth.login(new LoginRequest(request.getEmail(),request.getPassword())).isEmailVerified());
        assertThrows(BusinessException.class,()->auth.login(new LoginRequest(request.getEmail(),"wrong123!")));
    }

    @Test
    void resendAfterLosingSignupSession() {
        var request = new SignupRequest();
        request.setNickname("?????");
        request.setEmail("recover@example.com");
        request.setPassword("jpop1234!");
        String oldProof = AuthService.randomToken();
        String newProof = AuthService.randomToken();
        auth.signup(request, oldProof);

        var user = users.findByEmail(request.getEmail()).orElseThrow();
        jdbc.update("update auth_demo_email_tokens set sent_at = ? where user_id = ?",
                Timestamp.from(Instant.now().minusSeconds(61)), user.getId());

        assertEquals(ErrorCode.FORBIDDEN, assertThrows(BusinessException.class,
                () -> auth.resend(request.getEmail(), null, newProof)).getErrorCode());
        assertEquals(ErrorCode.UNAUTHORIZED, assertThrows(BusinessException.class,
                () -> auth.resend(request.getEmail(), "wrong123!", newProof)).getErrorCode());
        auth.resend(request.getEmail(), request.getPassword(), newProof);

        var sent = ArgumentCaptor.forClass(String.class);
        verify(mail, times(2)).sendVerificationEmail(eq(request.getEmail()), sent.capture());
        var links = sent.getAllValues();
        assertThrows(BusinessException.class, () -> auth.verify(links.get(0), oldProof));
        assertThrows(BusinessException.class, () -> auth.verify(links.get(1), oldProof));
        assertTrue(auth.verify(links.get(1), newProof).isEmailVerified());
        assertTrue(auth.login(new LoginRequest(request.getEmail(), request.getPassword())).isEmailVerified());
    }
}
