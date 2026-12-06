package com.sofzenix.esign.modules.auth;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody AuthService.RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody AuthService.LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@AuthenticationPrincipal AuthenticatedUser user) {
        authService.logout(user);
    }

    @GetMapping("/me")
    public AuthResponse.UserProfile me(@AuthenticationPrincipal AuthenticatedUser user) {
        return authService.profile(user);
    }

    @PostMapping("/otp/send")
    public AuthService.ChallengeResponse sendOtp(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestBody(required = false) AuthService.SendOtpRequest request) {
        return authService.sendOtp(user, request == null ? new AuthService.SendOtpRequest("EMAIL") : request);
    }

    @PostMapping("/otp/verify")
    public AuthResponse.UserProfile verifyOtp(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody AuthService.VerifyOtpRequest request) {
        return authService.verifyOtp(user, request);
    }

    @PostMapping("/forgot-password")
    public AuthService.ChallengeResponse forgotPassword(@Valid @RequestBody AuthService.ForgotPasswordRequest request) {
        return authService.forgotPassword(request);
    }

    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@Valid @RequestBody AuthService.ResetPasswordRequest request) {
        authService.resetPassword(request);
    }

    @PostMapping("/mfa/toggle")
    public AuthResponse.UserProfile toggleMfa(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestBody AuthService.MfaToggleRequest request) {
        return authService.toggleMfa(user, request);
    }
}
