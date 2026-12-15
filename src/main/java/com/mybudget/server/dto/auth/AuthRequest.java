
package com.mybudget.server.dto.auth;


import com.mybudget.server.util.Emails;
import jakarta.validation.constraints.NotBlank;

public class AuthRequest {
    @NotBlank
    private String username;
    @NotBlank
    private String password;


    // the Turnstile token from the page; checked only when needed
    private String captchaToken;

    // the page's language, for the email with the new-device code
    private String language;

    public AuthRequest(String username, String password) {
        this.username = username;
        this.password = password;
    }

    public @NotBlank String getUsername() {
        return Emails.normalize(username);
    }

    public @NotBlank String getPassword() {
        return password;
    }

    public String getCaptchaToken() {
        return captchaToken;
    }

    public void setCaptchaToken(String captchaToken) {
        this.captchaToken = captchaToken;
    }


    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }
}
