package com.tienda.users;

/**
 * Tipos de cuenta.
 * SUPERADMIN: todo el panel, incluidas las cuentas. ADMIN: todo el panel menos las cuentas.
 * CUSTOMER: solo compra en la tienda.
 */
public final class Roles {

    public static final String SUPERADMIN = "SUPERADMIN";
    public static final String ADMIN = "ADMIN";
    public static final String CUSTOMER = "CUSTOMER";

    private Roles() {
    }

    /** Quien puede entrar al panel de administración. */
    public static boolean isPanel(String role) {
        return ADMIN.equals(role) || SUPERADMIN.equals(role);
    }
}
