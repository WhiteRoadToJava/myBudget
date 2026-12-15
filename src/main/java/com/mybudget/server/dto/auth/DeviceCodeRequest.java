package com.mybudget.server.dto.auth;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

// the sign-in waiting for its code, and the code from the email (only for resend: no code)
@Data
public class DeviceCodeRequest {
    @NotBlank
    private String challengeId;
    private String code;
}