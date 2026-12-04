package com.tienda;

import com.tienda.auth.PasswordPolicy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Reglas de contraseña: estrictas para quien entra al panel, razonables para las clientas. */
class PasswordPolicyTest {

    private static final String EMAIL = "persona@lacuevita.test";

    private static boolean okPanel(String password) {
        return PasswordPolicy.problems(password, EMAIL, true).isEmpty();
    }

    private static boolean okCustomer(String password) {
        return PasswordPolicy.problems(password, EMAIL, false).isEmpty();
    }

    @Test
    @DisplayName("Panel: una contraseña larga y mezclada se acepta")
    void panelAcceptsStrongPassword() {
        assertThat(okPanel("Rosa-Azul#2026!")).isTrue();
        assertThat(okPanel("vK9$mQ2#xLp7wR")).isTrue();
    }

    @Test
    @DisplayName("Panel: se rechaza lo corto, lo sin mezcla y lo obvio")
    void panelRejectsWeakPasswords() {
        assertThat(okPanel("Aa1!aaaa")).as("muy corta").isFalse();
        assertThat(okPanel("abcdefghijkl")).as("solo minúsculas").isFalse();
        assertThat(okPanel("ABCDEFGHIJKL1!")).as("sin minúscula").isFalse();
        assertThat(okPanel("abcdefghijkl1!")).as("sin mayúscula").isFalse();
        assertThat(okPanel("Abcdefghijkl!")).as("sin número").isFalse();
        assertThat(okPanel("Abcdefghijkl1")).as("sin símbolo").isFalse();
        assertThat(okPanel("Password123!xyz")).as("contiene password").isFalse();
        assertThat(okPanel("LaCuevita#2026Ok")).as("contiene lacuevita").isFalse();
        assertThat(okPanel("Admin#Segura2026")).as("contiene admin").isFalse();
        assertThat(okPanel("Persona#Segura2026")).as("incluye su correo").isFalse();
    }

    @Test
    @DisplayName("Panel: el mensaje dice qué falta")
    void panelMessageExplainsWhatIsMissing() {
        assertThatThrownBy(() -> PasswordPolicy.require("abc", EMAIL, true))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("al menos 12 caracteres")
                .hasMessageContaining("mayúscula")
                .hasMessageContaining("número")
                .hasMessageContaining("símbolo");
    }

    @Test
    @DisplayName("Clientas: 8 caracteres bastan, pero no lo obvio")
    void customersNeedEightAndNothingObvious() {
        assertThat(okCustomer("ClientaPrueba123")).isTrue();
        assertThat(okCustomer("mi casita azul")).isTrue();
        assertThat(okCustomer("abc123")).as("corta").isFalse();
        assertThat(okCustomer("12345678")).as("solo números").isFalse();
        assertThat(okCustomer("98765432101")).as("solo números largos").isFalse();
        assertThat(okCustomer("password")).as("común").isFalse();
        assertThat(okCustomer("aaaaaaaaaa")).as("un solo carácter").isFalse();
        assertThat(okCustomer("persona2026")).as("incluye su correo").isFalse();
    }
}
