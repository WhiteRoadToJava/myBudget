package com.mybudget.server.controllers;

import com.mybudget.server.dto.user.UserRequset;
import com.mybudget.server.dto.user.UserResponse;
import com.mybudget.server.services.UserService;

import com.mybudget.server.services.user.AccountDeletionService;
import com.mybudget.server.util.UserUtils;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/user")
public class UserController {
private final UserService userService;
    private final AccountDeletionService accountDeletionService;
    private final UserUtils userUtils;



    @GetMapping("/user-info")
    public ResponseEntity<?> getUserInfo() {
    UserResponse response = userService.getUserInfo();
    return ResponseEntity.ok(response);
    }

@PatchMapping("update-user")
    public  ResponseEntity<UserResponse> updateUser(@RequestBody UserRequset requset){
        UserResponse response = userService.updateUser(requset);
        return  ResponseEntity.status(HttpStatus.OK).body(response);
}


    public record DeleteAccountRequest(String password) {
    }

    // Deletes the signed-in user and everything they own. Works after the subscription ended
    // too (WebConfig). A wrong password is 400, not 401 or 403: those sign the browser out.
    @PostMapping("/delete-account")
    public ResponseEntity<?> deleteAccount(@RequestBody DeleteAccountRequest request) {
        AccountDeletionService.Outcome outcome =
                accountDeletionService.delete(userUtils.getCurrentAuthenticatedUser(), request.password());
        return switch (outcome.result()) {
            case DELETED -> ResponseEntity.noContent().build();
            case WRONG_PASSWORD -> ResponseEntity.badRequest().body(Map.of("code", "WRONG_PASSWORD"));
            case ADMIN_ACCOUNT -> ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("code", "ADMIN_ACCOUNT"));
            case TOO_MANY_ATTEMPTS -> ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .header(HttpHeaders.RETRY_AFTER, String.valueOf(outcome.retryAfter()))
                    .body(Map.of("code", "TOO_MANY_ATTEMPTS", "retryAfter", outcome.retryAfter()));
        };
    }




}