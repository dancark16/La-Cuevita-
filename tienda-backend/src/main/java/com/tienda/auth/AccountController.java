package com.tienda.auth;

import com.tienda.auth.dto.AccessTokenResponse;
import com.tienda.auth.dto.AuthResponse;
import com.tienda.auth.dto.ChangePasswordRequest;
import com.tienda.security.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Cosas que una persona con sesión iniciada hace con su propia cuenta. */
@RestController
@RequestMapping("/api/account")
@RequiredArgsConstructor
public class AccountController {

    private final AuthService authService;
    private final RefreshCookieFactory cookieFactory;

    /**
     * Cambia la contraseña pidiendo la actual. Cierra las demás sesiones abiertas y deja
     * iniciada esta con credenciales nuevas, para que quien la cambió no tenga que volver a entrar.
     */
    @PutMapping("/password")
    public ResponseEntity<AccessTokenResponse> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            @AuthenticationPrincipal CustomUserDetails principal) {
        AuthResponse auth = authService.changePassword(principal.getUser().getId(), request);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookieFactory.create(auth.refreshToken()).toString())
                .body(new AccessTokenResponse(auth.accessToken(), auth.tokenType(), auth.expiresIn()));
    }
}
