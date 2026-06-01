package com.finflow.wallet.user;

import com.finflow.wallet.common.error.ApiException;
import com.finflow.wallet.common.error.ErrorCode;
import com.finflow.wallet.security.AppUserPrincipal;
import com.finflow.wallet.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;

    /** Authenticates credentials and mints an access + refresh token pair. */
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.email().toLowerCase(), request.password()));

        AppUserPrincipal principal = (AppUserPrincipal) authentication.getPrincipal();
        String subject = principal.getUserId().toString();
        String role = principal.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");

        log.info("User {} authenticated", subject);
        return AuthResponse.bearer(
                jwtService.generateAccessToken(subject, role),
                jwtService.generateRefreshToken(subject),
                jwtService.accessTtlSeconds());
    }

    /** Exchanges a valid refresh token for a fresh access + refresh pair. */
    @Transactional(readOnly = true)
    public AuthResponse refresh(RefreshRequest request) {
        var claims = jwtService.parse(request.refreshToken())
                .filter(jwtService::isRefreshToken)
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));

        UUID userId = UUID.fromString(claims.getSubject());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.of(ErrorCode.USER_NOT_FOUND));
        if (!user.isEnabled()) {
            throw ApiException.of(ErrorCode.ACCESS_DENIED, "Account is disabled");
        }

        return AuthResponse.bearer(
                jwtService.generateAccessToken(userId.toString(), user.getRole().name()),
                jwtService.generateRefreshToken(userId.toString()),
                jwtService.accessTtlSeconds());
    }
}
