package com.jpoparchive.back.member.service;

import org.springframework.context.annotation.Profile;
import jakarta.mail.MessagingException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.*;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;
import lombok.RequiredArgsConstructor;
import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import org.springframework.mail.MailException;

@Profile("auth-local")
@Service @RequiredArgsConstructor
public class EmailService {
    private final JavaMailSender mailSender;
    @Value("${app.mail-from}") private String sender;
    @Value("${app.verify-url}") private String verifyUrl;
    public void sendVerificationEmail(String email, String token) {
        String link=verifyUrl+"#token="+token;
        try {
            var message=mailSender.createMimeMessage();
            var helper=new MimeMessageHelper(message,true,"UTF-8");
            helper.setFrom(sender); helper.setTo(email);
            helper.setSubject("J-POP ARCHIVE 회원가입 인증");
            helper.setText("가입을 요청한 브라우저에서 인증 링크를 여세요. 30분 동안 유효합니다.\n"+link,
                "<p>본인이 가입을 요청한 경우에만 인증해 주세요. 30분 동안 유효합니다.</p>"
                +"<p><a style=\"background:#2457b8;color:white;padding:12px 20px;\" href=\""+HtmlUtils.htmlEscape(link)+"\">회원가입 수락 및 인증</a></p>"
                +"<p>가입을 요청한 브라우저에서 열고 확인 버튼을 눌러 주세요.</p>");
            mailSender.send(message);
        } catch (MessagingException | MailException ex) {
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE,"인증 메일 발송 실패. 메일 서버 연결을 확인하고 다시 시도해 주세요.");
        }
    }
}
