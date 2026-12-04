package com.tienda.auth;

import com.tienda.auth.dto.AuthResponse;
import com.tienda.auth.dto.LoginRequest;
import com.tienda.auth.dto.RefreshRequest;
import com.tienda.auth.dto.RegisterRequest;
import com.tienda.security.JwtService;
import com.tienda.users.Role;
import com.tienda.users.RoleRepository;
import com.tienda.users.User;
import com.tienda.users.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String DEFAULT_ROLE = "CUSTOMER";

    private final LoginAttemptService loginAttempts;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final GoogleTokenVerifier googleTokenVerifier;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyInUseException(request.email());
        }

        PasswordPolicy.require(request.password(), request.email(), false);

        Role role = roleRepository.findByName(DEFAULT_ROLE)
                .orElseThrow(() -> new IllegalStateException("Rol por defecto no configurado: " + DEFAULT_ROLE));

        User user = User.builder()
                .role(role)
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .enabled(true)
                .build();

        userRepository.save(user);

        return issueTokens(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String attemptKey = request.email().trim().toLowerCase();
        loginAttempts.checkAllowed(attemptKey);
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.email(), request.password()));
        } catch (org.springframework.security.core.AuthenticationException e) {
            loginAttempts.recordFailure(attemptKey);
            throw e;
        }
        loginAttempts.reset(attemptKey);

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new IllegalStateException("Usuario autenticado no encontrado"));

        return issueTokens(user);
    }

    @Transactional
    public AuthResponse loginWithGoogle(String idToken) {
        String email = googleTokenVerifier.verify(idToken).email();

        User user = userRepository.findByEmail(email).orElseGet(() -> {
            Role role = roleRepository.findByName(DEFAULT_ROLE)
                    .orElseThrow(() -> new IllegalStateException("Rol por defecto no configurado: " + DEFAULT_ROLE));
            return userRepository.save(User.builder()
                    .role(role)
                    .email(email)
                    .passwordHash(passwordEncoder.encode(java.util.UUID.randomUUID().toString()))
                    .enabled(true)
                    .build());
        });

        if (!user.isEnabled()) {
            throw new InvalidGoogleTokenException("La cuenta está deshabilitada");
        }
        return issueTokens(user);
    }

    @Transactional
    public AuthResponse refresh(RefreshRequest request) {
        String tokenValue = request.refreshToken();

        if (!jwtService.isTokenType(tokenValue, "refresh")) {
            throw new InvalidRefreshTokenException("El token no es un refresh token válido");
        }

        RefreshToken stored = refreshTokenRepository.findByToken(tokenValue)
                .orElseThrow(() -> new InvalidRefreshTokenException("Refresh token no reconocido"));

        if (stored.isRevoked() || stored.getExpiresAt().isBefore(java.time.Instant.now())) {
            throw new InvalidRefreshTokenException("Refresh token expirado o revocado");
        }

        stored.setRevoked(true);
        refreshTokenRepository.save(stored);

        return issueTokens(stored.getUser());
    }

    @Transactional
    public void logout(RefreshRequest request) {
        refreshTokenRepository.findByToken(request.refreshToken())
                .ifPresent(rt -> {
                    rt.setRevoked(true);
                    refreshTokenRepository.save(rt);
                });
    }

    /**
     * Cambia la contraseña de quien ya inició sesión. Pide la actual (aunque alguien tenga la sesión abierta
     * no puede cambiarla sin saberla), aplica la política de contraseñas y cierra las demás sesiones.
     */
    @Transactional
    public AuthResponse changePassword(java.util.UUID userId, com.tienda.auth.dto.ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalStateException("Usuario autenticado no encontrado"));

        // Mismo freno que el ingreso: si alguien con la sesión robada prueba contraseñas, se bloquea
        String attemptKey = "pwd:" + user.getEmail().toLowerCase();
        loginAttempts.checkAllowed(attemptKey);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            loginAttempts.recordFailure(attemptKey);
            throw new IllegalArgumentException("La contraseña actual no es correcta.");
        }
        loginAttempts.reset(attemptKey);

        if (request.currentPassword().equals(request.newPassword())) {
            throw new IllegalArgumentException("La contraseña nueva debe ser distinta de la actual.");
        }
        PasswordPolicy.require(request.newPassword(), user.getEmail(), com.tienda.users.Roles.isPanel(user.getRole().getName()));

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        refreshTokenRepository.revokeAllByUserId(user.getId());
        return issueTokens(user);
    }

    private AuthResponse issueTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail(), user.getRole().getName());
        String refreshTokenValue = jwtService.generateRefreshToken(user.getId(), user.getEmail());

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .token(refreshTokenValue)
                .expiresAt(jwtService.getRefreshTokenExpirationInstant())
                .revoked(false)
                .build();
        refreshTokenRepository.save(refreshToken);

        return new AuthResponse(
                accessToken,
                refreshTokenValue,
                "Bearer",
                jwtService.getAccessTokenExpirationSeconds());
    }
}
