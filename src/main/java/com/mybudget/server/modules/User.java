package com.mybudget.server.modules;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.mybudget.server.modules.enums.Role;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;

@Getter
@Setter
@Document(collection = "users")
public class User {

    @Id
    private String id;

    @Indexed(unique = true)
    // use the email regex pattern to validate the email format, use the email as the username for authentication.
    @Pattern(
            regexp = "^[a-zA-Z0-9._%+-]+@[a-zA-ZA-Z0-9.-]+\\.[a-zA-Z]{2,}$",
            message = "Invalid email format"
    )
    private String username;

    @Pattern(
            regexp = "^(?=.*[A-Z])(?=.*[0-9])(?=.*[!@#$%^&*()\\-_=+{};:,<.>])(?=.{8,})"
            + ".*$",
            message = "Password must be at least 8 characters long and contain at least "
            + "one uppercase letter, one number, and one special character"
    )
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;

    private Set<Role> roles;
    private String firstName;
    private String lastName;
    private String phone;
    // old free-text end date, read only as a fallback for subscriptionEndsAt
    private String expireDate;
    // last day with full access (Damascus time); null = not set yet
    private LocalDate subscriptionEndsAt;
    // true from registration until the first recorded payment
    private Boolean onTrial;
    @CreatedDate
    private String createdAt;
    // null = legacy account (treated as enabled), false = waiting for email activation, true = active
    private Boolean enabled;
    // true = the admin disabled the account (enabled is false too). Activation and a password
    // reset turn on an account that waits for activation, never one the admin turned off.
    private Boolean disabledByAdmin;
    @JsonIgnore
    private Instant passwordCreatedAt;
    // when the account trusted its first device. Until then the first sign-in needs no email
    // code; after it, a sign-in with no trusted device left (all signed out, password reset)
    // needs the code again.
    @JsonIgnore
    private Instant firstDeviceTrustedAt;
    private UserPreferences preferences;
    private UserLimits limits;

    public User() {
    }

    public User(String username, String password, Set<Role> roles) {
        this.username = username;
        this.password = password;
        this.roles = roles;
    }

    public User(String username, String password, String firstName, String lastName, String phone, String expireDate) {
        this.password = password;
        this.username = username;
        this.lastName = lastName;
        this.firstName = firstName;
        this.phone = phone;
        this.expireDate = expireDate;
    }
}
