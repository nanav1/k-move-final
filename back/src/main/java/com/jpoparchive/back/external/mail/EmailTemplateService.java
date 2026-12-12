package com.jpoparchive.back.external.mail;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

// 이메일 템플릿 처리
@Service
public class EmailTemplateService {

    // 이메일 인증 템플릿 경로
    private static final String VERIFICATION_TEMPLATE =
            "templates/mail/email-verification.html";

    // 이메일 인증 본문 생성
    public String createVerificationContent(
            String code,
            int expirationMinutes
    ) {

        String template = loadTemplate(VERIFICATION_TEMPLATE);

        return template
                .replace(
                        "{{verificationCode}}",
                        HtmlUtils.htmlEscape(code)
                )
                .replace(
                        "{{expirationMinutes}}",
                        String.valueOf(expirationMinutes)
                );
    }

    // HTML 템플릿 불러오기
    private String loadTemplate(String path) {

        ClassPathResource resource = new ClassPathResource(path);

        try (var inputStream = resource.getInputStream()) {

            return new String(
                    inputStream.readAllBytes(),
                    StandardCharsets.UTF_8
            );

        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INTERNAL_SERVER_ERROR);

        }
    }
}