package com.tienda.auth;

import com.tienda.users.Role;
import com.tienda.users.RoleRepository;
import com.tienda.users.User;
import com.tienda.users.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Crea el super administrador inicial en una instalación nueva.
 * Solo actúa si defines ADMIN_EMAIL y ADMIN_PASSWORD y ese correo aún no existe.
 * La contraseña no se vuelve a leer ni se cambia en los arranques siguientes.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.bootstrap.admin-email:}")
    private String email;

    @Value("${app.bootstrap.admin-password:}")
    private String password;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            return;
        }
        String normalized = email.trim().toLowerCase();
        if (userRepository.existsByEmail(normalized)) {
            return;
        }
        java.util.List<String> problems = PasswordPolicy.problems(password, normalized, true);
        if (!problems.isEmpty()) {
            log.warn("ADMIN_PASSWORD no es segura ({}): no se creó el administrador", String.join("; ", problems));
            return;
        }
        Role admin = roleRepository.findByName(com.tienda.users.Roles.SUPERADMIN)
                .orElseThrow(() -> new IllegalStateException("No existe el rol SUPERADMIN"));
        userRepository.save(User.builder()
                .role(admin)
                .email(normalized)
                .passwordHash(passwordEncoder.encode(password))
                .enabled(true)
                .build());
        log.info("Administrador inicial creado: {}", normalized);
    }
}
