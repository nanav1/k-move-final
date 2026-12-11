package com.jpoparchive.back;
import com.jpoparchive.back.member.dto.SignupRequest;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class SignupRequestTest {
    private SignupRequest request(String username,String email,String password) {
        var r=new SignupRequest();r.setNickname(username);r.setEmail(email);r.setPassword(password);return r;
    }
    @Test void invalidSignupTest() {
        try(var f=Validation.buildDefaultValidatorFactory()) {
            assertEquals(3,f.getValidator().validate(request("a","test123","1234")).size());
        }
    }
    @Test void validSignupTest() {
        try(var f=Validation.buildDefaultValidatorFactory()) {
            assertTrue(f.getValidator().validate(request("태열","test@example.com","jpop1234")).isEmpty());
        }
    }
}
