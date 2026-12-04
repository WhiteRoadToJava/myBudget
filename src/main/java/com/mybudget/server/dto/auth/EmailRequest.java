package com.mybudget.server.dto.auth;

import com.mybudget.server.util.Emails;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class EmailRequest {
    @NotBlank
    private String username;

    private String language;


    public String getUsername(){
        return Emails.normalize(username);
    }
}
