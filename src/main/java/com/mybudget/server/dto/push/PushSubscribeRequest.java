package com.mybudget.server.dto.push;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// what the browser gives (PushSubscription.toJSON()): the endpoint and its keys
public record PushSubscribeRequest(
        @NotBlank @Size(max = 1000) String endpoint,
        @NotNull @Valid Keys keys
) {
    public record Keys(@NotBlank @Size(max = 200) String p256dh, @NotBlank @Size(max = 100) String auth) {
    }
}
