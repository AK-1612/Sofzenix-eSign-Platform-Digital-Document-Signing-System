package com.sofzenix.esign.modules.auth;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
public class PlatformUser {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organization_id")
    private Organization organization;

    @Column(nullable = false, length = 200)
    private String fullName;

    @Column(nullable = false, unique = true, length = 320)
    private String email;

    @Column(length = 40)
    private String mobile;

    @Column(nullable = false, length = 200)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 60)
    private UserRole role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private UserStatus status;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private boolean emailVerified = false;

    @Column(nullable = false)
    private boolean mobileVerified = false;

    @Column(nullable = false)
    private boolean mfaEnabled = false;

    @Column(length = 128)
    private String otpCodeHash;

    @Column
    private Instant otpExpiresAt;

    @Column(length = 128)
    private String resetTokenHash;

    @Column
    private Instant resetTokenExpiresAt;

    protected PlatformUser() {
    }

    public PlatformUser(Organization organization, String fullName, String email, String mobile, String passwordHash, UserRole role) {
        this.id = UUID.randomUUID();
        this.organization = organization;
        this.fullName = fullName;
        this.email = email.toLowerCase();
        this.mobile = mobile;
        this.passwordHash = passwordHash;
        this.role = role;
        this.status = UserStatus.ACTIVE;
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Organization getOrganization() {
        return organization;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getMobile() {
        return mobile;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public UserRole getRole() {
        return role;
    }

    public UserStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void updateRole(UserRole role) {
        this.role = role;
    }

    public void updateStatus(UserStatus status) {
        this.status = status;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public boolean isMobileVerified() {
        return mobileVerified;
    }

    public boolean isMfaEnabled() {
        return mfaEnabled;
    }

    public String getOtpCodeHash() {
        return otpCodeHash;
    }

    public Instant getOtpExpiresAt() {
        return otpExpiresAt;
    }

    public String getResetTokenHash() {
        return resetTokenHash;
    }

    public Instant getResetTokenExpiresAt() {
        return resetTokenExpiresAt;
    }

    public void setOtpChallenge(String otpCodeHash, Instant expiresAt) {
        this.otpCodeHash = otpCodeHash;
        this.otpExpiresAt = expiresAt;
    }

    public void clearOtpChallenge() {
        this.otpCodeHash = null;
        this.otpExpiresAt = null;
    }

    public void markEmailVerified() {
        this.emailVerified = true;
    }

    public void markMobileVerified() {
        this.mobileVerified = true;
    }

    public void setMfaEnabled(boolean mfaEnabled) {
        this.mfaEnabled = mfaEnabled;
    }

    public void setResetToken(String resetTokenHash, Instant expiresAt) {
        this.resetTokenHash = resetTokenHash;
        this.resetTokenExpiresAt = expiresAt;
    }

    public void updatePasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
        this.resetTokenHash = null;
        this.resetTokenExpiresAt = null;
    }
}
