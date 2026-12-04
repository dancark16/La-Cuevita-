package com.tienda.users;

import com.tienda.auth.EmailAlreadyInUseException;
import com.tienda.auth.PasswordPolicy;
import com.tienda.auth.PasswordResetService;
import com.tienda.auth.RefreshTokenRepository;
import com.tienda.common.exception.ResourceNotFoundException;
import com.tienda.users.dto.UserAdminDtos.CreateUserRequest;
import com.tienda.users.dto.UserAdminDtos.UpdateUserRequest;
import com.tienda.users.dto.UserAdminDtos.UserSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** Administración de cuentas desde el panel (solo super administrador): crear cuentas, cambiar el tipo y activar o desactivar. */
@Service
@RequiredArgsConstructor
public class UserAdminService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final PasswordResetService passwordResetService;
    private final com.tienda.orders.OrderRepository orderRepository;
    private final com.tienda.customers.CustomerRepository customerRepository;

    @Transactional(readOnly = true)
    public Page<UserSummary> search(String q, String role, Pageable pageable) {
        String term = q == null || q.isBlank() ? null : q.trim();
        String roleName = role == null || role.isBlank() ? null : role;
        return userRepository.search(term, roleName, pageable).map(this::toSummary);
    }

    @Transactional
    public UserSummary create(CreateUserRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyInUseException(email);
        }
        String roleName = request.role() == null ? Roles.ADMIN : request.role();
        PasswordPolicy.require(request.password(), email, Roles.isPanel(roleName));
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new IllegalStateException("No existe el rol " + roleName));
        User user = userRepository.save(User.builder()
                .role(role)
                .email(email)
                .passwordHash(passwordEncoder.encode(request.password()))
                .enabled(true)
                .build());
        return toSummary(user);
    }

    @Transactional
    public UserSummary update(UUID id, UpdateUserRequest request, UUID actingUserId) {
        User user = get(id);
        boolean changesRole = request.role() != null && !request.role().equals(user.getRole().getName());
        boolean disables = Boolean.FALSE.equals(request.enabled()) && user.isEnabled();

        if (id.equals(actingUserId) && (changesRole || disables)) {
            throw new IllegalArgumentException("No puedes cambiar tu propio rol ni desactivar tu propia cuenta");
        }
        boolean losesSuperPower = user.getRole().getName().equals(Roles.SUPERADMIN) && user.isEnabled()
                && (changesRole || disables);
        if (losesSuperPower && userRepository.countByRoleNameAndEnabledTrue(Roles.SUPERADMIN) <= 1) {
            throw new IllegalArgumentException("Debe quedar al menos un super administrador activo");
        }

        if (changesRole) {
            Role role = roleRepository.findByName(request.role())
                    .orElseThrow(() -> new IllegalStateException("No existe el rol " + request.role()));
            user.setRole(role);
            // Que la persona vuelva a ingresar para que su nuevo tipo de cuenta se aplique al instante
            refreshTokenRepository.revokeAllByUserId(user.getId());
        }
        if (request.enabled() != null) {
            user.setEnabled(request.enabled());
            if (disables) {
                refreshTokenRepository.revokeAllByUserId(user.getId());
            }
        }
        return toSummary(userRepository.save(user));
    }

    /**
     * Elimina una cuenta. Devuelve true si se borró de verdad y false si tenía pedidos: en ese caso queda desactivada,
     * porque los pedidos y las facturas deben conservarse. Lo que la cuenta hizo (fotos, movimientos de stock) se conserva sin autor.
     */
    @Transactional
    public boolean delete(UUID id, UUID actingUserId) {
        User user = get(id);
        if (id.equals(actingUserId)) {
            throw new IllegalArgumentException("No puedes eliminar tu propia cuenta");
        }
        if (user.getRole().getName().equals(Roles.SUPERADMIN) && user.isEnabled()
                && userRepository.countByRoleNameAndEnabledTrue(Roles.SUPERADMIN) <= 1) {
            throw new IllegalArgumentException("Debe quedar al menos un super administrador activo");
        }
        refreshTokenRepository.revokeAllByUserId(id);
        if (orderRepository.existsByCustomerUser(id)) {
            user.setEnabled(false);
            userRepository.save(user);
            return false;
        }
        customerRepository.deleteByUserId(id);
        userRepository.delete(user);
        userRepository.flush();
        return true;
    }

    /** Envía a la persona un enlace para que cree su propia contraseña. */
    @Transactional
    public void sendResetLink(UUID id) {
        passwordResetService.requestReset(get(id).getEmail());
    }

    private User get(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado: " + id));
    }

    private UserSummary toSummary(User u) {
        return new UserSummary(u.getId(), u.getEmail(), u.getRole().getName(), u.isEnabled(), u.getCreatedAt());
    }
}
