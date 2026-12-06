package com.sofzenix.esign.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

import com.sofzenix.esign.modules.auth.AuthenticatedUser;
import com.sofzenix.esign.modules.auth.JwtService;
import com.sofzenix.esign.modules.auth.UserRole;
import com.sofzenix.esign.modules.webhooks.ApiKeyRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final ApiKeyRepository apiKeyRepository;

    public JwtAuthenticationFilter(JwtService jwtService, ApiKeyRepository apiKeyRepository) {
        this.jwtService = jwtService;
        this.apiKeyRepository = apiKeyRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String apiKey = request.getHeader("X-API-Key");
        String authorization = request.getHeader("Authorization");

        if (apiKey != null && !apiKey.isBlank()) {
            authenticateApiKey(apiKey.trim()).ifPresent(this::authenticate);
        } else if (authorization != null && authorization.startsWith("Bearer ")) {
            String token = authorization.substring(7).trim();
            if (token.startsWith("sof_live_")) {
                authenticateApiKey(token).ifPresent(this::authenticate);
            } else {
                jwtService.parse(token).ifPresent(this::authenticate);
            }
        }

        filterChain.doFilter(request, response);
    }

    private Optional<AuthenticatedUser> authenticateApiKey(String rawKey) {
        String keyHash = sha256(rawKey);
        return apiKeyRepository.findActiveByKeyHashWithRelations(keyHash)
                .map(record -> new AuthenticatedUser(
                        record.getCreatedBy().getId(),
                        record.getOrganization().getId(),
                        record.getCreatedBy().getEmail(),
                        UserRole.API_CLIENT));
    }

    private void authenticate(AuthenticatedUser user) {
        List<SimpleGrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_" + user.role().name()));
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(user, null, authorities);
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to hash API key", ex);
        }
    }
}
