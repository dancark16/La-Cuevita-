package com.tienda.auth;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Reglas de contraseña. Las cuentas que entran al panel (ADMIN y SUPERADMIN) tienen reglas más estrictas
 * que las clientas de la tienda. El frontend tiene una copia de estas reglas (shared/util/password-policy.ts)
 * para mostrar qué falta mientras se escribe: si cambias una, cambia la otra.
 */
public final class PasswordPolicy {

    public static final int MIN_PANEL = 12;
    public static final int MIN_CUSTOMER = 8;

    /** Contraseñas que nadie debería usar, en minúsculas. */
    private static final Set<String> COMMON = Set.of(
            "12345678", "123456789", "1234567890", "0123456789", "987654321", "11111111", "00000000",
            "password", "password1", "contrasena", "contraseña", "qwertyui", "qwerty123", "abc12345",
            "iloveyou", "admin123", "lacuevita", "lacuevita1", "lacuevita123");

    /** Palabras fáciles de adivinar que no deben aparecer dentro de una contraseña del panel. */
    private static final List<String> BANNED_PARTS = List.of(
            "password", "contrasena", "contraseña", "qwerty", "admin", "lacuevita", "cuevita", "123456", "abcdef");

    private PasswordPolicy() {
    }

    /** Lanza IllegalArgumentException (400) con lo que falta si la contraseña no cumple. */
    public static void require(String password, String email, boolean panel) {
        List<String> problems = problems(password, email, panel);
        if (!problems.isEmpty()) {
            throw new IllegalArgumentException("Contraseña poco segura: " + String.join("; ", problems) + ".");
        }
    }

    /** Lista lo que no cumple, en frases cortas. Vacía si la contraseña es válida. */
    public static List<String> problems(String password, String email, boolean panel) {
        List<String> out = new ArrayList<>();
        String value = password == null ? "" : password;
        String lower = value.toLowerCase();

        int min = panel ? MIN_PANEL : MIN_CUSTOMER;
        if (value.length() < min) {
            out.add("debe tener al menos " + min + " caracteres");
        }
        if (panel) {
            if (value.chars().noneMatch(Character::isUpperCase)) {
                out.add("debe incluir una letra mayúscula");
            }
            if (value.chars().noneMatch(Character::isLowerCase)) {
                out.add("debe incluir una letra minúscula");
            }
            if (value.chars().noneMatch(Character::isDigit)) {
                out.add("debe incluir un número");
            }
            if (value.chars().noneMatch(c -> !Character.isLetterOrDigit(c))) {
                out.add("debe incluir un símbolo (por ejemplo ! # $ %)");
            }
            if (BANNED_PARTS.stream().anyMatch(lower::contains)) {
                out.add("no debe contener palabras fáciles de adivinar como «password», «admin» o «lacuevita»");
            }
        } else if (!value.isEmpty() && value.chars().allMatch(Character::isDigit)) {
            out.add("no debe ser solo números");
        }
        if (COMMON.contains(lower)) {
            out.add("no debe ser una contraseña común");
        }
        if (value.length() > 1 && value.chars().distinct().count() == 1) {
            out.add("no debe ser un solo carácter repetido");
        }
        String local = localPart(email);
        if (local.length() >= 4 && lower.contains(local)) {
            out.add("no debe incluir tu correo");
        }
        return out;
    }

    private static String localPart(String email) {
        if (email == null) {
            return "";
        }
        int at = email.indexOf('@');
        return (at < 0 ? email : email.substring(0, at)).trim().toLowerCase();
    }
}
